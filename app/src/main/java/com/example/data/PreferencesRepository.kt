package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.RepeatModeOption
import com.example.core.model.SortOrder
import com.example.core.model.ThemeModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.retroDataStore: DataStore<Preferences> by preferencesDataStore(name = "retro_player_prefs")

data class UserPreferences(
    val themeMode: ThemeModeOption = ThemeModeOption.WARM_IVORY,
    val compactLayout: Boolean = false,
    val showArtwork: Boolean = true,
    val gaplessEnabled: Boolean = true,
    val crossfadeSeconds: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val resumeOnHeadset: Boolean = true,
    val volumeNormalization: Boolean = false,
    val defaultShuffle: Boolean = false,
    val defaultRepeat: RepeatModeOption = RepeatModeOption.OFF,
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Flat",
    val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostStrength: Float = 0f,
    val virtualizerStrength: Float = 0f,
    val channelBalance: Float = 0f,
    val sortOrder: SortOrder = SortOrder.RECENTLY_ADDED,
    val gridLibraryView: Boolean = false,
    val offlineMode: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val excludedFolders: Set<String> = emptySet(),
    val importedTreeUris: Set<String> = emptySet(),
    val jamendoClientId: String = "",
    val spotifyClientId: String = "",
    val appleMusicToken: String = "",
    val visualizerEnabled: Boolean = false,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COMPACT_LAYOUT = booleanPreferencesKey("compact_layout")
        val SHOW_ARTWORK = booleanPreferencesKey("show_artwork")
        val GAPLESS = booleanPreferencesKey("gapless_enabled")
        val CROSSFADE = floatPreferencesKey("crossfade_seconds")
        val SPEED = floatPreferencesKey("playback_speed")
        val RESUME_HEADSET = booleanPreferencesKey("resume_headset")
        val NORMALIZATION = booleanPreferencesKey("volume_normalization")
        val SHUFFLE = booleanPreferencesKey("default_shuffle")
        val REPEAT = stringPreferencesKey("default_repeat")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands_db")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val VIRTUALIZER = floatPreferencesKey("virtualizer")
        val BALANCE = floatPreferencesKey("channel_balance")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val GRID_VIEW = booleanPreferencesKey("grid_library_view")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val WIFI_ONLY_DL = booleanPreferencesKey("wifi_only_downloads")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val IMPORTED_TREES = stringSetPreferencesKey("imported_tree_uris")
        val JAMENDO_CLIENT_ID = stringPreferencesKey("jamendo_client_id")
        val SPOTIFY_CLIENT_ID = stringPreferencesKey("spotify_client_id")
        val APPLE_MUSIC_TOKEN = stringPreferencesKey("apple_music_token")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.retroDataStore.data.map { prefs ->
        val parsedBands = prefs[Keys.EQ_BANDS]
            ?.split(',')
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 5 }
            ?: listOf(0f, 0f, 0f, 0f, 0f)

        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeModeOption.valueOf(it) }.getOrNull()
            } ?: ThemeModeOption.WARM_IVORY,
            compactLayout = prefs[Keys.COMPACT_LAYOUT] ?: false,
            showArtwork = prefs[Keys.SHOW_ARTWORK] ?: true,
            gaplessEnabled = prefs[Keys.GAPLESS] ?: true,
            crossfadeSeconds = prefs[Keys.CROSSFADE] ?: 0f,
            playbackSpeed = prefs[Keys.SPEED] ?: 1.0f,
            resumeOnHeadset = prefs[Keys.RESUME_HEADSET] ?: true,
            volumeNormalization = prefs[Keys.NORMALIZATION] ?: false,
            defaultShuffle = prefs[Keys.SHUFFLE] ?: false,
            defaultRepeat = prefs[Keys.REPEAT]?.let {
                runCatching { RepeatModeOption.valueOf(it) }.getOrNull()
            } ?: RepeatModeOption.OFF,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = prefs[Keys.EQ_PRESET] ?: "Flat",
            eqBandsDb = parsedBands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0f,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0f,
            channelBalance = prefs[Keys.BALANCE] ?: 0f,
            sortOrder = prefs[Keys.SORT_ORDER]?.let {
                runCatching { SortOrder.valueOf(it) }.getOrNull()
            } ?: SortOrder.RECENTLY_ADDED,
            gridLibraryView = prefs[Keys.GRID_VIEW] ?: false,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DL] ?: true,
            excludedFolders = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            importedTreeUris = prefs[Keys.IMPORTED_TREES] ?: emptySet(),
            jamendoClientId = prefs[Keys.JAMENDO_CLIENT_ID] ?: "",
            spotifyClientId = prefs[Keys.SPOTIFY_CLIENT_ID] ?: "",
            appleMusicToken = prefs[Keys.APPLE_MUSIC_TOKEN] ?: "",
            visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeModeOption) {
        context.retroDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCompactLayout(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.COMPACT_LAYOUT] = enabled }
    }

    suspend fun setShowArtwork(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.SHOW_ARTWORK] = enabled }
    }

    suspend fun setGaplessEnabled(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Float) {
        context.retroDataStore.edit { it[Keys.CROSSFADE] = seconds.coerceIn(0f, 12f) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.retroDataStore.edit { it[Keys.SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setResumeOnHeadset(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.RESUME_HEADSET] = enabled }
    }

    suspend fun setVolumeNormalization(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.NORMALIZATION] = enabled }
    }

    suspend fun setDefaultShuffle(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setDefaultRepeat(mode: RepeatModeOption) {
        context.retroDataStore.edit { it[Keys.REPEAT] = mode.name }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqPresetAndBands(preset: String, bandsDb: List<Float>) {
        context.retroDataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = preset
            prefs[Keys.EQ_BANDS] = bandsDb.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Float) {
        context.retroDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0f, 1f) }
    }

    suspend fun setVirtualizerStrength(strength: Float) {
        context.retroDataStore.edit { it[Keys.VIRTUALIZER] = strength.coerceIn(0f, 1f) }
    }

    suspend fun setChannelBalance(balance: Float) {
        context.retroDataStore.edit { it[Keys.BALANCE] = balance.coerceIn(-1f, 1f) }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.retroDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setGridLibraryView(grid: Boolean) {
        context.retroDataStore.edit { it[Keys.GRID_VIEW] = grid }
    }

    suspend fun setOfflineMode(offline: Boolean) {
        context.retroDataStore.edit { it[Keys.OFFLINE_MODE] = offline }
    }

    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        context.retroDataStore.edit { it[Keys.WIFI_ONLY_DL] = wifiOnly }
    }

    suspend fun toggleExcludedFolder(folderPath: String) {
        context.retroDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet()
            prefs[Keys.EXCLUDED_FOLDERS] = if (folderPath in current) current - folderPath else current + folderPath
        }
    }

    suspend fun addImportedTreeUri(uriString: String) {
        context.retroDataStore.edit { prefs ->
            val current = prefs[Keys.IMPORTED_TREES] ?: emptySet()
            prefs[Keys.IMPORTED_TREES] = current + uriString
        }
    }

    suspend fun setJamendoClientId(clientId: String) {
        context.retroDataStore.edit { it[Keys.JAMENDO_CLIENT_ID] = clientId.trim() }
    }

    suspend fun setSpotifyClientId(clientId: String) {
        context.retroDataStore.edit { it[Keys.SPOTIFY_CLIENT_ID] = clientId.trim() }
    }

    suspend fun setAppleMusicToken(token: String) {
        context.retroDataStore.edit { it[Keys.APPLE_MUSIC_TOKEN] = token.trim() }
    }

    suspend fun setVisualizerEnabled(enabled: Boolean) {
        context.retroDataStore.edit { it[Keys.VISUALIZER_ENABLED] = enabled }
    }
}
