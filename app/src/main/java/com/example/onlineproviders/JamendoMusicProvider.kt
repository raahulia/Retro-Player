package com.example.onlineproviders

import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.data.PreferencesRepository
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.first
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class JamendoHeaders(
    @Json(name = "status") val status: String? = null,
    @Json(name = "code") val code: Int = 0,
    @Json(name = "error_message") val errorMessage: String? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoMusicInfo(
    @Json(name = "tags") val tags: JamendoTags? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoTags(
    @Json(name = "genres") val genres: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoTrackDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "duration") val durationSec: Long = 0L,
    @Json(name = "artist_id") val artistId: String = "",
    @Json(name = "artist_name") val artistName: String = "Independent Artist",
    @Json(name = "album_id") val albumId: String = "",
    @Json(name = "album_name") val albumName: String = "Single",
    @Json(name = "releasedate") val releaseDate: String? = null,
    @Json(name = "audio") val audioUrl: String? = null,
    @Json(name = "audiodownload") val audioDownloadUrl: String? = null,
    @Json(name = "audiodownload_allowed") val audioDownloadAllowed: Boolean = false,
    @Json(name = "image") val image: String? = null,
    @Json(name = "album_image") val albumImage: String? = null,
    @Json(name = "license_ccurl") val licenseUrl: String? = null,
    @Json(name = "musicinfo") val musicInfo: JamendoMusicInfo? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoAlbumDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "artist_id") val artistId: String = "",
    @Json(name = "artist_name") val artistName: String = "",
    @Json(name = "releasedate") val releaseDate: String? = null,
    @Json(name = "image") val image: String? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoArtistDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "image") val image: String? = null,
    @Json(name = "joindate") val joinDate: String? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoPlaylistDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "creationdate") val creationDate: String? = null,
    @Json(name = "user_name") val userName: String? = null,
)

@JsonClass(generateAdapter = true)
data class JamendoPlaylistTracksWrapper(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String? = null,
    @Json(name = "tracks") val tracks: List<JamendoTrackDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class JamendoResponse<T>(
    @Json(name = "headers") val headers: JamendoHeaders? = null,
    @Json(name = "results") val results: List<T> = emptyList(),
)

interface JamendoApiService {
    @GET("tracks/")
    suspend fun getTracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 25,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("include") include: String = "musicinfo",
        @Query("namesearch") nameSearch: String? = null,
        @Query("tags") tags: String? = null,
        @Query("album_id") albumId: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("id") id: String? = null,
        @Query("order") order: String = "popularity_week",
    ): JamendoResponse<JamendoTrackDto>

    @GET("albums/")
    suspend fun getAlbums(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 20,
        @Query("namesearch") nameSearch: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("id") id: String? = null,
        @Query("order") order: String = "popularity_week",
    ): JamendoResponse<JamendoAlbumDto>

    @GET("artists/")
    suspend fun getArtists(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 20,
        @Query("namesearch") nameSearch: String? = null,
        @Query("id") id: String? = null,
        @Query("order") order: String = "popularity_week",
    ): JamendoResponse<JamendoArtistDto>

    @GET("playlists/")
    suspend fun getPlaylists(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 12,
        @Query("order") order: String = "creationdate_desc",
    ): JamendoResponse<JamendoPlaylistDto>

    @GET("playlists/tracks/")
    suspend fun getPlaylistTracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("id") playlistId: String,
        @Query("audioformat") audioFormat: String = "mp32",
    ): JamendoResponse<JamendoPlaylistTracksWrapper>
}

class JamendoMusicProvider(
    retrofit: Retrofit,
    private val preferencesRepository: PreferencesRepository,
) : MusicProvider {

    private val api: JamendoApiService = retrofit.create(JamendoApiService::class.java)

    override val providerId: String = "jamendo"
    override val displayName: String = "Jamendo Independent"
    override val capabilities = ProviderCapabilities(
        supportsStreaming = true,
        supportsDownloads = true,
        supportsRecommendations = true,
        supportsPlaylists = true,
    )

    private suspend fun getClientId(): String {
        return preferencesRepository.preferencesFlow.first().jamendoClientId.trim()
    }

    override suspend fun getStatus(): ProviderStatus {
        val clientId = getClientId()
        val configured = clientId.isNotBlank()
        return ProviderStatus(
            providerId = providerId,
            displayName = displayName,
            subtitle = "Creative Commons & independent catalog",
            licenseSummary = "CC-licensed streaming and eligible downloads via official Jamendo v3 API",
            connectionState = if (configured) ProviderConnectionState.CONNECTED else ProviderConnectionState.NOT_CONFIGURED,
            capabilities = capabilities,
            statusDetail = if (configured) {
                "Client ID configured (${clientId.take(4)}••••)"
            } else {
                "Enter your Jamendo Developer Client ID to enable streaming and CC downloads"
            },
        )
    }

    override suspend fun verifyConnection(): ProviderResult<ProviderStatus> {
        val clientId = getClientId()
        if (clientId.isBlank()) {
            return ProviderResult.Error("Jamendo Client ID is not configured.", requiresSetup = true)
        }
        return runCatching {
            val response = api.getTracks(clientId = clientId, limit = 1)
            val code = response.headers?.code ?: 0
            if (code != 0) {
                ProviderResult.Error(response.headers?.errorMessage ?: "Jamendo rejected the Client ID (code $code).")
            } else {
                ProviderResult.Success(getStatus())
            }
        }.getOrElse { err ->
            ProviderResult.Error(err.localizedMessage ?: "Network error contacting Jamendo.")
        }
    }

    override suspend fun searchTracks(query: String, genre: String?): ProviderResult<List<Track>> {
        val clientId = getClientId()
        if (clientId.isBlank()) {
            return ProviderResult.Error("Configure Jamendo Client ID in Online Providers.", requiresSetup = true)
        }
        return runCatching {
            val resp = api.getTracks(
                clientId = clientId,
                nameSearch = query.takeIf { it.isNotBlank() },
                tags = genre?.takeIf { it.isNotBlank() },
            )
            if ((resp.headers?.code ?: 0) != 0) {
                ProviderResult.Error(resp.headers?.errorMessage ?: "Jamendo API error.")
            } else {
                ProviderResult.Success(resp.results.mapNotNull { it.toDomain() })
            }
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Unable to fetch Jamendo tracks.") }
    }

    override suspend fun searchArtists(query: String): ProviderResult<List<Artist>> {
        val clientId = getClientId()
        if (clientId.isBlank()) {
            return ProviderResult.Error("Configure Jamendo Client ID in Online Providers.", requiresSetup = true)
        }
        return runCatching {
            val resp = api.getArtists(clientId = clientId, nameSearch = query.takeIf { it.isNotBlank() })
            if ((resp.headers?.code ?: 0) != 0) {
                ProviderResult.Error(resp.headers?.errorMessage ?: "Jamendo API error.")
            } else {
                ProviderResult.Success(resp.results.map { it.toDomain() })
            }
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Unable to fetch artists.") }
    }

    override suspend fun searchAlbums(query: String): ProviderResult<List<Album>> {
        val clientId = getClientId()
        if (clientId.isBlank()) {
            return ProviderResult.Error("Configure Jamendo Client ID in Online Providers.", requiresSetup = true)
        }
        return runCatching {
            val resp = api.getAlbums(clientId = clientId, nameSearch = query.takeIf { it.isNotBlank() })
            if ((resp.headers?.code ?: 0) != 0) {
                ProviderResult.Error(resp.headers?.errorMessage ?: "Jamendo API error.")
            } else {
                ProviderResult.Success(resp.results.map { it.toDomain() })
            }
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Unable to fetch albums.") }
    }

    override suspend fun getTrackDetails(trackId: String): ProviderResult<Track?> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        val rawId = trackId.removePrefix("jamendo_track_")
        return runCatching {
            val resp = api.getTracks(clientId = clientId, id = rawId, limit = 1)
            ProviderResult.Success(resp.results.firstOrNull()?.toDomain())
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Track lookup failed.") }
    }

    override suspend fun getArtistDetails(artistId: String): ProviderResult<Artist?> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        val rawId = artistId.removePrefix("jamendo_artist_")
        return runCatching {
            val resp = api.getArtists(clientId = clientId, id = rawId, limit = 1)
            ProviderResult.Success(resp.results.firstOrNull()?.toDomain())
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Artist lookup failed.") }
    }

    override suspend fun getAlbumDetails(albumId: String): ProviderResult<Album?> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        val rawId = albumId.removePrefix("jamendo_album_")
        return runCatching {
            val resp = api.getAlbums(clientId = clientId, id = rawId, limit = 1)
            ProviderResult.Success(resp.results.firstOrNull()?.toDomain())
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Album lookup failed.") }
    }

    override suspend fun getAlbumTracks(albumId: String): ProviderResult<List<Track>> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        val rawId = albumId.removePrefix("jamendo_album_")
        return runCatching {
            val resp = api.getTracks(clientId = clientId, albumId = rawId, limit = 50, order = "track_position")
            ProviderResult.Success(resp.results.mapNotNull { it.toDomain() })
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Album tracks lookup failed.") }
    }

    override suspend fun getCuratedPlaylists(): ProviderResult<List<Playlist>> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        return runCatching {
            val resp = api.getPlaylists(clientId = clientId)
            ProviderResult.Success(
                resp.results.map {
                    Playlist(
                        id = "jamendo_pl_${it.id}",
                        name = it.name,
                        description = "Curated by ${it.userName ?: "Jamendo"}",
                        sourceType = SourceType.AUTH_STREAM,
                        providerId = providerId,
                        isCurated = true,
                    )
                }
            )
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Playlist lookup failed.") }
    }

    override suspend fun getPlaylistTracks(playlistId: String): ProviderResult<List<Track>> {
        val clientId = getClientId()
        if (clientId.isBlank()) return ProviderResult.Error("Jamendo not configured.", requiresSetup = true)
        val rawId = playlistId.removePrefix("jamendo_pl_")
        return runCatching {
            val resp = api.getPlaylistTracks(clientId = clientId, playlistId = rawId)
            val tracks = resp.results.firstOrNull()?.tracks.orEmpty().mapNotNull { it.toDomain() }
            ProviderResult.Success(tracks)
        }.getOrElse { ProviderResult.Error(it.localizedMessage ?: "Playlist tracks failed.") }
    }

    override suspend fun getRecommendations(genres: List<String>): ProviderResult<List<Track>> {
        val tag = genres.firstOrNull()?.lowercase()?.trim()
        return searchTracks(query = "", genre = tag)
    }

    private fun JamendoTrackDto.toDomain(): Track? {
        val stream = audioUrl?.takeIf { it.startsWith("https://") } ?: return null
        val dl = audioDownloadUrl?.takeIf { audioDownloadAllowed && it.startsWith("https://") }
        val art = (albumImage ?: image)?.takeIf { it.startsWith("https://") }
        val yearInt = releaseDate?.take(4)?.toIntOrNull() ?: 0
        val genreStr = musicInfo?.tags?.genres?.firstOrNull().orEmpty()
        return Track(
            id = "jamendo_track_$id",
            title = name,
            artist = artistName,
            artistId = "jamendo_artist_${artistId.ifBlank { artistName.hashCode().toString() }}",
            album = albumName.ifBlank { "Single" },
            albumId = "jamendo_album_${albumId.ifBlank { id }}",
            durationMs = durationSec * 1000L,
            artworkUri = art,
            playbackUri = stream,
            localFilePath = null,
            sourceType = SourceType.AUTH_STREAM,
            providerId = providerId,
            mimeType = "audio/mpeg",
            genre = genreStr,
            year = yearInt,
            isDownloadable = dl != null,
            downloadUrl = dl,
            licenseInfo = licenseUrl ?: "Creative Commons (Jamendo)",
        )
    }

    private fun JamendoAlbumDto.toDomain(): Album {
        return Album(
            id = "jamendo_album_$id",
            title = name,
            artist = artistName,
            artistId = "jamendo_artist_$artistId",
            artworkUri = image?.takeIf { it.startsWith("https://") },
            year = releaseDate?.take(4)?.toIntOrNull() ?: 0,
            sourceType = SourceType.AUTH_STREAM,
            providerId = providerId,
        )
    }

    private fun JamendoArtistDto.toDomain(): Artist {
        return Artist(
            id = "jamendo_artist_$id",
            name = name,
            artworkUri = image?.takeIf { it.startsWith("https://") },
            sourceType = SourceType.AUTH_STREAM,
            providerId = providerId,
        )
    }
}
