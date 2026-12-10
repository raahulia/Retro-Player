package com.example

import android.app.Application
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.BackgroundExecutor
import androidx.media3.common.util.UnstableApi
import com.example.audiofx.RetroAudioEffectsEngine
import com.example.data.MusicRepository
import com.example.data.PreferencesRepository
import com.example.database.RetroDatabase
import com.example.downloads.RetroDownloadManager
import com.example.musiclibrary.LocalMusicScanner
import com.example.onlineproviders.AppleMusicProviderAdapter
import com.example.onlineproviders.JamendoMusicProvider
import com.example.onlineproviders.OnlineCatalogRepository
import com.example.onlineproviders.SpotifyProviderAdapter
import com.example.playback.PlaybackController
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val database: RetroDatabase = RetroDatabase.getInstance(application)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    val localMusicScanner: LocalMusicScanner = LocalMusicScanner(application)
    val audioEffectsEngine: RetroAudioEffectsEngine = RetroAudioEffectsEngine(application)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
            }
        }
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val jamendoRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://api.jamendo.com/v3.0/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val musicRepository: MusicRepository = MusicRepository(
        songDao = database.songDao(),
        playlistDao = database.playlistDao(),
        historyAndQueueDao = database.historyAndQueueDao(),
        downloadDao = database.downloadDao(),
        scanner = localMusicScanner,
        preferencesRepository = preferencesRepository,
    )

    val jamendoMusicProvider: JamendoMusicProvider = JamendoMusicProvider(
        retrofit = jamendoRetrofit,
        preferencesRepository = preferencesRepository,
    )

    val spotifyProvider: SpotifyProviderAdapter = SpotifyProviderAdapter(preferencesRepository)
    val appleMusicProvider: AppleMusicProviderAdapter = AppleMusicProviderAdapter(preferencesRepository)

    val onlineCatalogRepository: OnlineCatalogRepository = OnlineCatalogRepository(
        jamendoProvider = jamendoMusicProvider,
        spotifyProvider = spotifyProvider,
        appleMusicProvider = appleMusicProvider,
        preferencesRepository = preferencesRepository,
        musicRepository = musicRepository,
    )

    val downloadManager: RetroDownloadManager = RetroDownloadManager(
        context = application,
        okHttpClient = okHttpClient,
        musicRepository = musicRepository,
        preferencesRepository = preferencesRepository,
    )

    val playbackController: PlaybackController = PlaybackController(
        context = application,
        musicRepository = musicRepository,
        preferencesRepository = preferencesRepository,
        effectsEngine = audioEffectsEngine,
    )
}

class RetroPlayerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        configureMedia3CarProviderSafeguard(this)
        container = AppContainer(this)
    }

    companion object {
        private const val CAR_CONNECTION_AUTHORITY = "androidx.car.app.connection"
        private const val CAR_OBSERVER_PREFIX = "androidx.media3.session.AndroidAutoConnectionStateObserver"

        @OptIn(UnstableApi::class)
        fun configureMedia3CarProviderSafeguard(context: Context) {
            val hasCarProvider = runCatching {
                context.packageManager.resolveContentProvider(CAR_CONNECTION_AUTHORITY, 0) != null
            }.getOrDefault(false)

            if (!hasCarProvider) {
                val delegate = Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "ExoPlayer:BackgroundExecutor").apply { isDaemon = true }
                }
                BackgroundExecutor.set { command ->
                    if (command.javaClass.name.startsWith(CAR_OBSERVER_PREFIX)) {
                        return@set
                    }
                    delegate.execute(command)
                }
            }
        }
    }
}
