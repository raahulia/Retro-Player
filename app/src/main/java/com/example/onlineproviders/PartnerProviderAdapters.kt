package com.example.onlineproviders

import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.Track
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * Modular adapter for Spotify Web API / App Remote configuration.
 * Full streaming requires an authorized Spotify Client ID + Spotify App Remote SDK / Premium session;
 * Retro Player never fabricates tracks or scrapes unauthorized streams.
 */
class SpotifyProviderAdapter(
    private val preferencesRepository: PreferencesRepository,
) : MusicProvider {
    override val providerId: String = "spotify"
    override val displayName: String = "Spotify Connect"
    override val capabilities = ProviderCapabilities(
        supportsStreaming = false,
        supportsDownloads = false,
        supportsRecommendations = false,
        supportsPlaylists = false,
    )

    override suspend fun getStatus(): ProviderStatus {
        val clientId = preferencesRepository.preferencesFlow.first().spotifyClientId.trim()
        val hasId = clientId.isNotBlank()
        return ProviderStatus(
            providerId = providerId,
            displayName = displayName,
            subtitle = "Authorized Spotify developer integration",
            licenseSummary = "Requires user-registered Spotify Client ID & Spotify App Remote SDK authorization. Offline downloads are not exported outside Spotify.",
            connectionState = if (hasId) ProviderConnectionState.ERROR else ProviderConnectionState.NOT_CONFIGURED,
            capabilities = capabilities,
            statusDetail = if (hasId) {
                "Client ID saved (${clientId.take(4)}••••). Full playback requires Spotify App installed & PKCE/App Remote linking."
            } else {
                "Not connected. Add a Spotify Client ID to prepare authorized linking."
            },
        )
    }

    override suspend fun verifyConnection(): ProviderResult<ProviderStatus> {
        val status = getStatus()
        return if (status.connectionState == ProviderConnectionState.NOT_CONFIGURED) {
            ProviderResult.Error("Spotify Client ID is required.", requiresSetup = true)
        } else {
            ProviderResult.Error("Spotify playback requires installing the official Spotify App Remote SDK / user OAuth redirect.", requiresSetup = false)
        }
    }

    override suspend fun searchTracks(query: String, genre: String?) = notReadyError()
    override suspend fun searchArtists(query: String) = notReadyError()
    override suspend fun searchAlbums(query: String) = notReadyError()
    override suspend fun getTrackDetails(trackId: String) = notReadyError()
    override suspend fun getArtistDetails(artistId: String) = notReadyError()
    override suspend fun getAlbumDetails(albumId: String) = notReadyError()
    override suspend fun getAlbumTracks(albumId: String) = notReadyError()
    override suspend fun getCuratedPlaylists() = notReadyError()
    override suspend fun getPlaylistTracks(playlistId: String) = notReadyError()
    override suspend fun getRecommendations(genres: List<String>) = notReadyError()

    private fun notReadyError(): ProviderResult.Error = ProviderResult.Error(
        "Spotify streaming requires user OAuth + App Remote authorization.",
        requiresSetup = true,
    )
}

/**
 * Modular adapter for Apple Music (MusicKit for Android).
 * Never fakes playback or scrapes DRM streams.
 */
class AppleMusicProviderAdapter(
    private val preferencesRepository: PreferencesRepository,
) : MusicProvider {
    override val providerId: String = "apple_music"
    override val displayName: String = "Apple Music (MusicKit)"
    override val capabilities = ProviderCapabilities(
        supportsStreaming = false,
        supportsDownloads = false,
        supportsRecommendations = false,
        supportsPlaylists = false,
    )

    override suspend fun getStatus(): ProviderStatus {
        val token = preferencesRepository.preferencesFlow.first().appleMusicToken.trim()
        val hasToken = token.isNotBlank()
        return ProviderStatus(
            providerId = providerId,
            displayName = displayName,
            subtitle = "Authorized MusicKit integration",
            licenseSummary = "Requires Apple Developer MusicKit JWT developer token & active Apple Music user token.",
            connectionState = if (hasToken) ProviderConnectionState.ERROR else ProviderConnectionState.NOT_CONFIGURED,
            capabilities = capabilities,
            statusDetail = if (hasToken) {
                "Developer token stored. MusicKit Android binary SDK is required for DRM playback."
            } else {
                "Not connected. Enter a MusicKit Developer Token to configure."
            },
        )
    }

    override suspend fun verifyConnection(): ProviderResult<ProviderStatus> {
        val status = getStatus()
        return if (status.connectionState == ProviderConnectionState.NOT_CONFIGURED) {
            ProviderResult.Error("Apple Music Developer Token is not configured.", requiresSetup = true)
        } else {
            ProviderResult.Error("MusicKit Android SDK integration is needed for Apple Music DRM playback.", requiresSetup = false)
        }
    }

    override suspend fun searchTracks(query: String, genre: String?) = notReadyError()
    override suspend fun searchArtists(query: String) = notReadyError()
    override suspend fun searchAlbums(query: String) = notReadyError()
    override suspend fun getTrackDetails(trackId: String) = notReadyError()
    override suspend fun getArtistDetails(artistId: String) = notReadyError()
    override suspend fun getAlbumDetails(albumId: String) = notReadyError()
    override suspend fun getAlbumTracks(albumId: String) = notReadyError()
    override suspend fun getCuratedPlaylists() = notReadyError()
    override suspend fun getPlaylistTracks(playlistId: String) = notReadyError()
    override suspend fun getRecommendations(genres: List<String>) = notReadyError()

    private fun notReadyError(): ProviderResult.Error = ProviderResult.Error(
        "Apple Music streaming requires MusicKit developer & user tokens.",
        requiresSetup = true,
    )
}
