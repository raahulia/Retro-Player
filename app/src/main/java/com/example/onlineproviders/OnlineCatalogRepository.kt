package com.example.onlineproviders

import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.Track
import com.example.data.MusicRepository
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

data class OnlineCatalogState(
    val isLoading: Boolean = false,
    val providerStatuses: List<ProviderStatus> = emptyList(),
    val featuredAlbums: List<Album> = emptyList(),
    val recommendedTracks: List<Track> = emptyList(),
    val popularArtists: List<Artist> = emptyList(),
    val curatedPlaylists: List<Playlist> = emptyList(),
    val selectedGenre: String = "All",
    val errorMessage: String? = null,
    val requiresProviderSetup: Boolean = false,
)

class OnlineCatalogRepository(
    val jamendoProvider: JamendoMusicProvider,
    val spotifyProvider: SpotifyProviderAdapter,
    val appleMusicProvider: AppleMusicProviderAdapter,
    private val preferencesRepository: PreferencesRepository,
    private val musicRepository: MusicRepository,
) {
    val allProviders: List<MusicProvider> = listOf(
        jamendoProvider,
        spotifyProvider,
        appleMusicProvider,
    )

    private val _catalogState = MutableStateFlow(OnlineCatalogState())
    val catalogState: StateFlow<OnlineCatalogState> = _catalogState.asStateFlow()

    suspend fun refreshProviderStatuses(): List<ProviderStatus> {
        val statuses = allProviders.map { it.getStatus() }
        _catalogState.update { it.copy(providerStatuses = statuses) }
        return statuses
    }

    suspend fun refreshExploreCatalog(genre: String = _catalogState.value.selectedGenre) {
        val prefs = preferencesRepository.preferencesFlow.first()
        val statuses = refreshProviderStatuses()
        if (prefs.offlineMode) {
            _catalogState.update {
                it.copy(
                    isLoading = false,
                    selectedGenre = genre,
                    providerStatuses = statuses,
                    errorMessage = "Offline mode is active. Disable Offline Mode in Settings to browse online catalogs.",
                    requiresProviderSetup = false,
                )
            }
            return
        }

        val jamendoReady = statuses.firstOrNull { it.providerId == "jamendo" }?.connectionState == ProviderConnectionState.CONNECTED
        if (!jamendoReady) {
            _catalogState.update {
                it.copy(
                    isLoading = false,
                    selectedGenre = genre,
                    providerStatuses = statuses,
                    featuredAlbums = emptyList(),
                    recommendedTracks = emptyList(),
                    popularArtists = emptyList(),
                    curatedPlaylists = emptyList(),
                    requiresProviderSetup = true,
                    errorMessage = null,
                )
            }
            return
        }

        _catalogState.update { it.copy(isLoading = true, selectedGenre = genre, errorMessage = null, requiresProviderSetup = false) }

        val genreQuery = genre.takeIf { it != "All" }?.lowercase()
        val tracksRes = jamendoProvider.searchTracks(query = "", genre = genreQuery)
        val albumsRes = jamendoProvider.searchAlbums(query = "")
        val artistsRes = jamendoProvider.searchArtists(query = "")
        val playlistsRes = jamendoProvider.getCuratedPlaylists()

        val tracks = (tracksRes as? ProviderResult.Success)?.data.orEmpty()
        if (tracks.isNotEmpty()) {
            musicRepository.cacheOnlineTracks(tracks)
        }

        val err = (tracksRes as? ProviderResult.Error)?.message

        _catalogState.update {
            it.copy(
                isLoading = false,
                featuredAlbums = (albumsRes as? ProviderResult.Success)?.data.orEmpty(),
                recommendedTracks = tracks,
                popularArtists = (artistsRes as? ProviderResult.Success)?.data.orEmpty(),
                curatedPlaylists = (playlistsRes as? ProviderResult.Success)?.data.orEmpty(),
                errorMessage = err,
                requiresProviderSetup = (tracksRes as? ProviderResult.Error)?.requiresSetup ?: false,
            )
        }
    }

    suspend fun searchOnline(query: String): Triple<List<Track>, List<Album>, List<Artist>> {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (prefs.offlineMode || query.isBlank()) return Triple(emptyList(), emptyList(), emptyList())
        if (prefs.jamendoClientId.isBlank()) return Triple(emptyList(), emptyList(), emptyList())

        val tracks = (jamendoProvider.searchTracks(query) as? ProviderResult.Success)?.data.orEmpty()
        val albums = (jamendoProvider.searchAlbums(query) as? ProviderResult.Success)?.data.orEmpty()
        val artists = (jamendoProvider.searchArtists(query) as? ProviderResult.Success)?.data.orEmpty()
        if (tracks.isNotEmpty()) musicRepository.cacheOnlineTracks(tracks)
        return Triple(tracks, albums, artists)
    }

    suspend fun getOnlineAlbumTracks(albumId: String): List<Track> {
        val tracks = (jamendoProvider.getAlbumTracks(albumId) as? ProviderResult.Success)?.data.orEmpty()
        if (tracks.isNotEmpty()) musicRepository.cacheOnlineTracks(tracks)
        return tracks
    }

    suspend fun getOnlinePlaylistTracks(playlistId: String): List<Track> {
        val tracks = (jamendoProvider.getPlaylistTracks(playlistId) as? ProviderResult.Success)?.data.orEmpty()
        if (tracks.isNotEmpty()) musicRepository.cacheOnlineTracks(tracks)
        return tracks
    }
}
