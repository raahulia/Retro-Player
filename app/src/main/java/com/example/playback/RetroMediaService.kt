package com.example.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.example.MainActivity
import com.example.RetroPlayerApplication
import com.example.core.model.Track
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class ChannelBalanceAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var balance: Float = 0f // -1f (left only) .. 0f (center) .. 1f (right only)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount == 2) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bal = balance.coerceIn(-1f, 1f)
        val leftGain = if (bal > 0f) 1f - bal else 1f
        val rightGain = if (bal < 0f) 1f + bal else 1f

        val outBuffer = replaceOutputBuffer(remaining)
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        outBuffer.order(ByteOrder.LITTLE_ENDIAN)

        while (inputBuffer.remaining() >= 4) {
            val l = (inputBuffer.short * leftGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            val r = (inputBuffer.short * rightGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outBuffer.putShort(l)
            outBuffer.putShort(r)
        }
        outBuffer.flip()
    }
}

@OptIn(UnstableApi::class)
class RetroMediaService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer
    private val balanceProcessor = ChannelBalanceAudioProcessor()
    private var progressJob: Job? = null
    private var crossfadeSeconds: Float = 0f

    override fun onCreate() {
        super.onCreate()
        val app = application as RetroPlayerApplication
        val effectsEngine = app.container.audioEffectsEngine

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(balanceProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                effectsEngine.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                effectsEngine.setPlaybackActive(isPlaying)
                if (isPlaying) {
                    startCrossfadeAndHistoryMonitor()
                } else {
                    persistCurrentProgress()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                player.volume = 1.0f
                val trackId = mediaItem?.mediaId ?: return
                serviceScope.launch(Dispatchers.IO) {
                    val song = app.container.database.songDao().getSongById(trackId)?.toDomain()
                    if (song != null) {
                        app.container.musicRepository.recordTrackPlayed(song, 0L)
                    }
                }
            }
        })

        effectsEngine.attachToSession(player.audioSessionId)

        serviceScope.launch {
            app.container.preferencesRepository.preferencesFlow.collect { prefs ->
                balanceProcessor.balance = prefs.channelBalance
                crossfadeSeconds = prefs.crossfadeSeconds
                player.setPlaybackSpeed(prefs.playbackSpeed)
                player.pauseAtEndOfMediaItems = !prefs.gaplessEnabled
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaLibrarySession = MediaLibrarySession.Builder(
            this,
            player,
            RetroLibraryCallback(),
        )
            .setSessionActivity(sessionActivity)
            .build()
    }

    private fun startCrossfadeAndHistoryMonitor() {
        if (progressJob?.isActive == true) return
        progressJob = serviceScope.launch {
            var tickCount = 0
            while (isActive) {
                if (player.isPlaying) {
                    val duration = player.duration
                    val pos = player.currentPosition
                    val fadeMs = (crossfadeSeconds * 1000f).toLong()
                    if (fadeMs > 500L && duration > fadeMs * 2 && player.hasNextMediaItem()) {
                        val remaining = duration - pos
                        if (remaining in 1..fadeMs) {
                            player.volume = (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.15f, 1f)
                        } else if (pos < fadeMs) {
                            player.volume = (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.25f, 1f)
                        } else if (player.volume != 1.0f) {
                            player.volume = 1.0f
                        }
                    } else if (player.volume != 1.0f) {
                        player.volume = 1.0f
                    }

                    tickCount++
                    if (tickCount % 20 == 0) {
                        persistCurrentProgress()
                    }
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentProgress() {
        val app = application as RetroPlayerApplication
        val mediaId = player.currentMediaItem?.mediaId ?: return
        val position = player.currentPosition.coerceAtLeast(0L)
        serviceScope.launch(Dispatchers.IO) {
            app.container.musicRepository.updateTrackResumePosition(mediaId, position)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaLibrarySession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        progressJob?.cancel()
        persistCurrentProgress()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private inner class RetroLibraryCallback : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootItem = MediaItem.Builder()
                .setMediaId("retro_root")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("Retro Player Library")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val app = application as RetroPlayerApplication
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch(Dispatchers.IO) {
                val tracks = app.container.musicRepository.availableSongs.first()
                val items = tracks.map { trackToMediaItem(it) }
                future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
            }
            return future
        }
    }

    companion object {
        fun trackToMediaItem(track: Track): MediaItem {
            val uri = track.localFilePath?.takeIf {
                it.startsWith("/") || it.startsWith("file://") || it.startsWith("content://")
            }?.let { path ->
                if (path.startsWith("/")) Uri.fromFile(java.io.File(path)) else Uri.parse(path)
            } ?: Uri.parse(track.playbackUri)

            val extras = Bundle().apply {
                putString("sourceType", track.sourceType.name)
                putString("providerId", track.providerId)
            }

            return MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.artworkUri?.let(Uri::parse))
                        .setIsPlayable(true)
                        .setIsBrowsable(false)
                        .setExtras(extras)
                        .build()
                )
                .build()
        }
    }
}
