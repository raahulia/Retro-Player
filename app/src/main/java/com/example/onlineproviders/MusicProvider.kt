package com.example.onlineproviders

import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.Track

enum class ProviderConnectionState {
    NOT_CONFIGURED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class ProviderCapabilities(
    val supportsStreaming: Boolean,
    val supportsDownloads: Boolean,
    val supportsRecommendations: Boolean,
    val supportsPlaylists: Boolean,
)

data class ProviderStatus(
    val providerId: String,
    val displayName: String,
    val subtitle: String,
    val licenseSummary: String,
    val connectionState: ProviderConnectionState,
    val capabilities: ProviderCapabilities,
    val statusDetail: String,
)

sealed class ProviderResult<out T> {
    data class Success<T>(val data: T) : ProviderResult<T>()
    data class Error(val message: String, val requiresSetup: Boolean = false) : ProviderResult<Nothing>()
}

interface MusicProvider {
    val providerId: String
    val displayName: String
    val capabilities: ProviderCapabilities

    suspend fun getStatus(): ProviderStatus
    suspend fun verifyConnection(): ProviderResult<ProviderStatus>
    suspend fun searchTracks(query: String, genre: String? = null): ProviderResult<List<Track>>
    suspend fun searchArtists(query: String): ProviderResult<List<Artist>>
    suspend fun searchAlbums(query: String): ProviderResult<List<Album>>
    suspend fun getTrackDetails(trackId: String): ProviderResult<Track?>
    suspend fun getArtistDetails(artistId: String): ProviderResult<Artist?>
    suspend fun getAlbumDetails(albumId: String): ProviderResult<Album?>
    suspend fun getAlbumTracks(albumId: String): ProviderResult<List<Track>>
    suspend fun getCuratedPlaylists(): ProviderResult<List<Playlist>>
    suspend fun getPlaylistTracks(playlistId: String): ProviderResult<List<Track>>
    suspend fun getRecommendations(genres: List<String> = emptyList()): ProviderResult<List<Track>>
}
