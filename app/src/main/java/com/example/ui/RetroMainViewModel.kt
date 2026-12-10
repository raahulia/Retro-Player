package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.audiofx.AudioFxState
import com.example.audiofx.RetroAudioEffectsEngine
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.DownloadRecord
import com.example.core.model.Playlist
import com.example.core.model.RepeatModeOption
import com.example.core.model.SortOrder
import com.example.core.model.ThemeModeOption
import com.example.core.model.Track
import com.example.data.UserPreferences
import com.example.downloads.StorageMetrics
import com.example.onlineproviders.OnlineCatalogState
import com.example.onlineproviders.ProviderResult
import com.example.playback.PlaybackUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchFilterCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
}

data class SearchUiState(
    val query: String = "",
    val category: SearchFilterCategory = SearchFilterCategory.ALL,
    val isLoading: Boolean = false,
    val songs: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

class RetroMainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val musicRepo = container.musicRepository
    private val prefsRepo = container.preferencesRepository
    private val playbackController = container.playbackController
    private val audioFxEngine = container.audioEffectsEngine
    private val onlineRepo = container.onlineCatalogRepository
    private val downloadManager = container.downloadManager
    private val scanner = container.localMusicScanner

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val allTracks: StateFlow<List<Track>> = musicRepo.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableTracks: StateFlow<List<Track>> = musicRepo.availableSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sortedLibraryTracks: StateFlow<List<Track>> = combine(
        availableTracks,
        preferences,
    ) { tracks, prefs ->
        when (prefs.sortOrder) {
            SortOrder.RECENTLY_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
            SortOrder.TITLE_ASC -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST_ASC -> tracks.sortedBy { it.artist.lowercase() }
            SortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
            SortOrder.MOST_PLAYED -> tracks.sortedByDescending { it.playCount }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<Track>> = musicRepo.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<Track>> = musicRepo.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = musicRepo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = musicRepo.derivedAlbums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = musicRepo.derivedArtists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadRecord>> = musicRepo.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<String>> = musicRepo.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val audioFxState: StateFlow<AudioFxState> = audioFxEngine.state
    val onlineCatalogState: StateFlow<OnlineCatalogState> = onlineRepo.catalogState

    private val _storageMetrics = MutableStateFlow(StorageMetrics())
    val storageMetrics: StateFlow<StorageMetrics> = _storageMetrics.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(scanner.hasAudioPermission())
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private var searchJob: Job? = null

    init {
        playbackController.connect()

        viewModelScope.launch {
            prefsRepo.preferencesFlow.collectLatest { prefs ->
                audioFxEngine.applyPreferences(
                    eqEnabled = prefs.eqEnabled,
                    preset = prefs.eqPreset,
                    bandsDb = prefs.eqBandsDb,
                    bassBoostStrength = prefs.bassBoostStrength,
                    virtualizerStrength = prefs.virtualizerStrength,
                    channelBalance = prefs.channelBalance,
                    volumeNormalization = prefs.volumeNormalization,
                    visualizerEnabled = prefs.visualizerEnabled,
                )
            }
        }

        viewModelScope.launch {
            allTracks.collectLatest { tracks ->
                playbackController.refreshTrackMetadataInQueue(tracks)
            }
        }

        viewModelScope.launch {
            if (scanner.hasAudioPermission()) {
                rescanLocalLibrary(silent = true)
            }
            refreshStorageMetrics()
            onlineRepo.refreshProviderStatuses()
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted || scanner.hasAudioPermission()
        if (granted) {
            rescanLocalLibrary(silent = false)
        } else {
            _statusBanner.value = "Audio permission denied. Use Import Files or Browse Folder to add tracks."
        }
    }

    fun onRecordAudioPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVisualizerEnabled(granted)
            audioFxEngine.refreshSystemAudioState()
        }
    }

    fun rescanLocalLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            _hasAudioPermission.value = scanner.hasAudioPermission()
            _isScanning.value = true
            val count = musicRepo.rescanLocalLibrary()
            _isScanning.value = false
            refreshStorageMetrics()
            if (!silent) {
                _statusBanner.value = "Scan complete: $count local track(s) indexed."
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            val imported = musicRepo.importAudioFiles(uris)
            _isScanning.value = false
            refreshStorageMetrics()
            _statusBanner.value = "Imported ${imported.size} audio file(s)."
        }
    }

    fun importMusicFolder(treeUri: Uri?) {
        if (treeUri == null) return
        viewModelScope.launch {
            _isScanning.value = true
            val count = musicRepo.importMusicFolder(treeUri)
            _isScanning.value = false
            refreshStorageMetrics()
            _statusBanner.value = "Indexed $count audio file(s) from folder."
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun refreshStorageMetrics() {
        viewModelScope.launch {
            _storageMetrics.value = downloadManager.computeStorageMetrics()
        }
    }

    fun refreshExplore(genre: String = onlineCatalogState.value.selectedGenre) {
        viewModelScope.launch {
            onlineRepo.refreshExploreCatalog(genre)
        }
    }

    fun observePlaylist(playlistId: String): Flow<Playlist?> = musicRepo.observePlaylist(playlistId)
    fun observePlaylistTracks(playlistId: String): Flow<List<Track>> = musicRepo.observePlaylistTracks(playlistId)

    suspend fun fetchOnlineAlbumTracks(albumId: String): List<Track> = onlineRepo.getOnlineAlbumTracks(albumId)
    suspend fun fetchOnlinePlaylistTracks(playlistId: String): List<Track> = onlineRepo.getOnlinePlaylistTracks(playlistId)

    fun playTrack(track: Track, queue: List<Track> = availableTracks.value) {
        playbackController.playTrack(track, queue)
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        playbackController.playTracks(tracks, startIndex, shuffle)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekToFraction(fraction: Float) = playbackController.seekToFraction(fraction)
    fun nextTrack() = playbackController.next()
    fun previousTrack() = playbackController.previous()
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)
    fun addToQueueNext(track: Track) {
        playbackController.addToQueueNext(track)
        _statusBanner.value = "Added \"${track.title}\" to play next."
    }

    fun addToQueueEnd(track: Track) {
        playbackController.addToQueueEnd(track)
        _statusBanner.value = "Added \"${track.title}\" to queue."
    }

    fun jumpToQueueIndex(index: Int) = playbackController.jumpToQueueIndex(index)
    fun moveQueueItem(from: Int, to: Int) = playbackController.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playbackController.removeQueueItem(index)
    fun clearUpNext() = playbackController.clearUpNext()
    fun shuffleUpNext() = playbackController.shuffleUpNext()
    fun clearPlaybackError() = playbackController.clearError()

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch { musicRepo.toggleFavorite(trackId) }
    }

    fun toggleFollowArtist(artist: Artist) {
        viewModelScope.launch { musicRepo.toggleFollowArtist(artist) }
    }

    fun toggleSaveAlbum(album: Album) {
        viewModelScope.launch { musicRepo.toggleSaveAlbum(album) }
    }

    fun createPlaylist(name: String, description: String = "", trackIds: List<String> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            musicRepo.createPlaylist(name, description, trackIds)
            _statusBanner.value = "Created playlist \"$name\"."
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val ids = playbackState.value.queue.map { it.id }
        if (ids.isEmpty() || name.isBlank()) return
        createPlaylist(name, "Saved from playback queue", ids)
    }

    fun updatePlaylistDetails(playlistId: String, name: String, description: String, coverUri: String?) {
        viewModelScope.launch { musicRepo.updatePlaylistDetails(playlistId, name, description, coverUri) }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            musicRepo.cacheOnlineTracks(listOf(track))
            musicRepo.addTracksToPlaylist(playlistId, listOf(track.id))
            _statusBanner.value = "Added \"${track.title}\" to playlist."
        }
    }

    fun addTracksToPlaylist(playlistId: String, trackIds: List<String>) {
        viewModelScope.launch {
            musicRepo.addTracksToPlaylist(playlistId, trackIds)
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch { musicRepo.removeTrackFromPlaylist(playlistId, trackId) }
    }

    fun reorderPlaylistTracks(playlistId: String, orderedIds: List<String>) {
        viewModelScope.launch { musicRepo.reorderPlaylistTracks(playlistId, orderedIds) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { musicRepo.deletePlaylist(playlistId) }
    }

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchState.update {
                it.copy(isLoading = false, songs = emptyList(), albums = emptyList(), artists = emptyList(), playlists = emptyList())
            }
            return
        }
        searchJob = viewModelScope.launch {
            _searchState.update { it.copy(isLoading = true) }
            delay(280L)
            executeSearch(query)
        }
    }

    fun submitSearch(query: String = _searchState.value.query) {
        if (query.isBlank()) return
        viewModelScope.launch {
            musicRepo.recordSearchQuery(query)
            _searchState.update { it.copy(query = query, isLoading = true) }
            executeSearch(query)
        }
    }

    fun setSearchCategory(category: SearchFilterCategory) {
        _searchState.update { it.copy(category = category) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { musicRepo.clearSearchHistory() }
    }

    private suspend fun executeSearch(query: String) {
        val q = query.trim().lowercase()
        val localSongs = availableTracks.value.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q)
        }
        val localAlbums = albums.value.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
        val localArtists = artists.value.filter {
            it.name.lowercase().contains(q) || it.genre.lowercase().contains(q)
        }
        val localPlaylists = playlists.value.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
        }

        val (onlineSongs, onlineAlbums, onlineArtists) = onlineRepo.searchOnline(query)

        _searchState.update {
            it.copy(
                isLoading = false,
                songs = (localSongs + onlineSongs).distinctBy { t -> t.id },
                albums = (localAlbums + onlineAlbums).distinctBy { a -> a.id },
                artists = (localArtists + onlineArtists).distinctBy { a -> a.id },
                playlists = localPlaylists,
            )
        }
    }

    // Equalizer & Audio FX controls
    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setEqEnabled(enabled) }
    }

    fun selectEqPreset(presetName: String) {
        val preset = RetroAudioEffectsEngine.BUILT_IN_PRESETS.firstOrNull { it.name == presetName } ?: return
        viewModelScope.launch { prefsRepo.setEqPresetAndBands(preset.name, preset.bandsDb) }
    }

    fun setEqBandLevel(bandIndex: Int, dbValue: Float) {
        val current = preferences.value.eqBandsDb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = dbValue.coerceIn(audioFxState.value.minBandDb, audioFxState.value.maxBandDb)
            viewModelScope.launch { prefsRepo.setEqPresetAndBands("Custom", current) }
        }
    }

    fun resetEqualizer() {
        viewModelScope.launch {
            prefsRepo.setEqPresetAndBands("Flat", listOf(0f, 0f, 0f, 0f, 0f))
            prefsRepo.setBassBoostStrength(0f)
            prefsRepo.setVirtualizerStrength(0f)
            prefsRepo.setChannelBalance(0f)
        }
    }

    fun setBassBoost(strength: Float) {
        viewModelScope.launch { prefsRepo.setBassBoostStrength(strength) }
    }

    fun setVirtualizer(strength: Float) {
        viewModelScope.launch { prefsRepo.setVirtualizerStrength(strength) }
    }

    fun setChannelBalance(balance: Float) {
        viewModelScope.launch { prefsRepo.setChannelBalance(balance) }
    }

    fun setMediaVolumeFraction(fraction: Float) {
        audioFxEngine.setSystemVolumeFraction(fraction)
    }

    fun toggleVisualizer(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVisualizerEnabled(enabled) }
    }

    // Downloads
    fun enqueueDownload(track: Track) {
        downloadManager.enqueueDownload(track)
        _statusBanner.value = "Queued download: ${track.title}"
        refreshStorageMetrics()
    }

    fun pauseDownload(trackId: String) = downloadManager.pauseDownload(trackId)
    fun resumeDownload(record: DownloadRecord) = downloadManager.resumeDownload(record)
    fun removeDownload(trackId: String) {
        downloadManager.removeDownload(trackId)
        refreshStorageMetrics()
    }

    fun clearCache() {
        viewModelScope.launch {
            val cleared = downloadManager.clearCache()
            refreshStorageMetrics()
            _statusBanner.value = "Cleared ${com.example.core.model.formatBytes(cleared)} cached data."
        }
    }

    // Online Provider setup
    fun saveJamendoClientId(clientId: String) {
        viewModelScope.launch {
            prefsRepo.setJamendoClientId(clientId)
            val res = onlineRepo.jamendoProvider.verifyConnection()
            onlineRepo.refreshProviderStatuses()
            _statusBanner.value = when (res) {
                is ProviderResult.Success -> "Jamendo connected."
                is ProviderResult.Error -> res.message
            }
            if (res is ProviderResult.Success) {
                onlineRepo.refreshExploreCatalog()
            }
        }
    }

    fun disconnectProvider(providerId: String) {
        viewModelScope.launch {
            when (providerId) {
                "jamendo" -> prefsRepo.setJamendoClientId("")
                "spotify" -> prefsRepo.setSpotifyClientId("")
                "apple_music" -> prefsRepo.setAppleMusicToken("")
            }
            onlineRepo.refreshProviderStatuses()
            onlineRepo.refreshExploreCatalog()
            _statusBanner.value = "Provider disconnected."
        }
    }

    fun saveSpotifyClientId(clientId: String) {
        viewModelScope.launch {
            prefsRepo.setSpotifyClientId(clientId)
            onlineRepo.refreshProviderStatuses()
        }
    }

    fun saveAppleMusicToken(token: String) {
        viewModelScope.launch {
            prefsRepo.setAppleMusicToken(token)
            onlineRepo.refreshProviderStatuses()
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeModeOption) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setCompactLayout(enabled: Boolean) = viewModelScope.launch { prefsRepo.setCompactLayout(enabled) }
    fun setShowArtwork(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowArtwork(enabled) }
    fun setGaplessEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setGaplessEnabled(enabled) }
    fun setCrossfadeSeconds(seconds: Float) = viewModelScope.launch { prefsRepo.setCrossfadeSeconds(seconds) }
    fun setResumeOnHeadset(enabled: Boolean) = viewModelScope.launch { prefsRepo.setResumeOnHeadset(enabled) }
    fun setVolumeNormalization(enabled: Boolean) = viewModelScope.launch { prefsRepo.setVolumeNormalization(enabled) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { prefsRepo.setSortOrder(order) }
    fun setGridLibraryView(grid: Boolean) = viewModelScope.launch { prefsRepo.setGridLibraryView(grid) }
    fun setOfflineMode(offline: Boolean) = viewModelScope.launch { prefsRepo.setOfflineMode(offline) }
    fun setWifiOnlyDownloads(wifiOnly: Boolean) = viewModelScope.launch { prefsRepo.setWifiOnlyDownloads(wifiOnly) }
    fun toggleExcludedFolder(folderPath: String) = viewModelScope.launch {
        prefsRepo.toggleExcludedFolder(folderPath)
        rescanLocalLibrary(silent = true)
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}

class RetroViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return RetroMainViewModel(container) as T
    }
}
