package com.example.data

import android.net.Uri
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.DownloadRecord
import com.example.core.model.Playlist
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.database.DownloadDao
import com.example.database.DownloadEntity
import com.example.database.FollowedArtistEntity
import com.example.database.HistoryAndQueueDao
import com.example.database.PlaylistDao
import com.example.database.PlaylistEntity
import com.example.database.PlaylistTrackCrossRef
import com.example.database.QueueItemEntity
import com.example.database.RecentlyPlayedEntity
import com.example.database.SavedAlbumEntity
import com.example.database.SearchHistoryEntity
import com.example.database.SongDao
import com.example.database.SongEntity
import com.example.musiclibrary.LocalMusicScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class MusicRepository(
    private val songDao: SongDao,
    private val playlistDao: PlaylistDao,
    private val historyAndQueueDao: HistoryAndQueueDao,
    private val downloadDao: DownloadDao,
    private val scanner: LocalMusicScanner,
    private val preferencesRepository: PreferencesRepository,
) {
    val allSongs: Flow<List<Track>> = songDao.observeAllSongs().map { list -> list.map { it.toDomain() } }

    val availableSongs: Flow<List<Track>> = combine(
        allSongs,
        preferencesRepository.preferencesFlow,
    ) { songs, prefs ->
        if (prefs.offlineMode) songs.filter { it.isOfflineAvailable } else songs
    }

    val favoriteSongs: Flow<List<Track>> = songDao.observeFavorites().map { list -> list.map { it.toDomain() } }

    val recentlyPlayed: Flow<List<Track>> = historyAndQueueDao.observeRecentlyPlayed()
        .map { list -> list.map { it.toDomain() } }

    val mostRecentPlaybackProgress: Flow<RecentlyPlayedEntity?> = historyAndQueueDao.observeMostRecentProgress()

    val playlists: Flow<List<Playlist>> = combine(
        playlistDao.observePlaylists(),
        playlistDao.observeAllCrossRefs(),
        allSongs,
    ) { entities, crossRefs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        entities.map { entity ->
            val pRefs = refsByPlaylist[entity.id].orEmpty().sortedBy { it.position }
            val pTracks = pRefs.mapNotNull { trackMap[it.trackId] }
            entity.toDomain(
                trackCount = pTracks.size,
                totalDurationMs = pTracks.sumOf { it.durationMs },
            )
        }
    }

    val searchHistory: Flow<List<String>> = historyAndQueueDao.observeSearchHistory()
        .map { list -> list.map { it.query } }

    val followedArtistIds: Flow<Set<String>> = historyAndQueueDao.observeFollowedArtists()
        .map { list -> list.map { it.artistId }.toSet() }

    val savedAlbumIds: Flow<Set<String>> = historyAndQueueDao.observeSavedAlbums()
        .map { list -> list.map { it.albumId }.toSet() }

    val downloads: Flow<List<DownloadRecord>> = downloadDao.observeAllDownloads()
        .map { list -> list.map { it.toDomain() } }

    val derivedAlbums: Flow<List<Album>> = combine(availableSongs, savedAlbumIds) { tracks, savedIds ->
        tracks.groupBy { it.albumId }.map { (albumId, group) ->
            val first = group.first()
            Album(
                id = albumId,
                title = first.album,
                artist = first.artist,
                artistId = first.artistId,
                artworkUri = group.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                year = group.maxOfOrNull { it.year } ?: 0,
                trackCount = group.size,
                totalDurationMs = group.sumOf { it.durationMs },
                sourceType = if (group.any { it.sourceType == SourceType.LOCAL }) SourceType.LOCAL else first.sourceType,
                providerId = first.providerId,
                isSaved = albumId in savedIds,
            )
        }.sortedBy { it.title.lowercase() }
    }

    val derivedArtists: Flow<List<Artist>> = combine(availableSongs, followedArtistIds) { tracks, followedIds ->
        tracks.groupBy { it.artistId }.map { (artistId, group) ->
            val first = group.first()
            Artist(
                id = artistId,
                name = first.artist,
                artworkUri = group.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                genre = group.firstOrNull { it.genre.isNotBlank() }?.genre.orEmpty(),
                trackCount = group.size,
                albumCount = group.map { it.albumId }.distinct().size,
                sourceType = if (group.any { it.sourceType == SourceType.LOCAL }) SourceType.LOCAL else first.sourceType,
                providerId = first.providerId,
                isFollowed = artistId in followedIds,
            )
        }.sortedBy { it.name.lowercase() }
    }

    fun observePlaylist(playlistId: String): Flow<Playlist?> = combine(
        playlistDao.observePlaylistById(playlistId),
        playlistDao.observePlaylistTracks(playlistId),
    ) { entity, tracks ->
        entity?.toDomain(
            trackCount = tracks.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
        )
    }

    fun observePlaylistTracks(playlistId: String): Flow<List<Track>> =
        playlistDao.observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } }

    suspend fun rescanLocalLibrary(): Int {
        val prefs = preferencesRepository.preferencesFlow.first()
        val existingLocal = songDao.getLocalSongsSnapshot().associateBy { it.id }

        val mediaStoreTracks = scanner.scanMediaStore(prefs.excludedFolders)
        val treeTracks = prefs.importedTreeUris.flatMap { uriStr ->
            scanner.scanSafTree(Uri.parse(uriStr), prefs.excludedFolders)
        }
        val safIndividualExisting = existingLocal.values
            .filter { it.id.startsWith("saf_") && it.folderPath == "Imported Files" }
            .map { it.toDomain() }

        val combined = (mediaStoreTracks + treeTracks + safIndividualExisting).distinctBy { it.id }

        val merged = combined.map { track ->
            val old = existingLocal[track.id]
            SongEntity.fromDomain(
                track.copy(
                    isFavorite = old?.isFavorite ?: track.isFavorite,
                    playCount = old?.playCount ?: track.playCount,
                    lastPlayedAt = old?.lastPlayedAt ?: track.lastPlayedAt,
                )
            )
        }

        val currentIds = merged.map { it.id }.toSet()
        val staleIds = existingLocal.keys.filter { it !in currentIds }
        if (staleIds.isNotEmpty()) {
            songDao.deleteSongsByIds(staleIds)
        }
        if (merged.isNotEmpty()) {
            songDao.upsertSongs(merged)
        }
        return merged.size
    }

    suspend fun importAudioFiles(uris: List<Uri>): List<Track> {
        val imported = scanner.importAudioDocuments(uris)
        if (imported.isNotEmpty()) {
            val existing = songDao.getSongsByIds(imported.map { it.id }).associateBy { it.id }
            val merged = imported.map { track ->
                val old = existing[track.id]
                SongEntity.fromDomain(
                    track.copy(
                        isFavorite = old?.isFavorite ?: false,
                        playCount = old?.playCount ?: 0,
                        lastPlayedAt = old?.lastPlayedAt ?: 0L,
                    )
                )
            }
            songDao.upsertSongs(merged)
        }
        return imported
    }

    suspend fun importMusicFolder(treeUri: Uri): Int {
        preferencesRepository.addImportedTreeUri(treeUri.toString())
        val prefs = preferencesRepository.preferencesFlow.first()
        val imported = scanner.scanSafTree(treeUri, prefs.excludedFolders)
        if (imported.isNotEmpty()) {
            val existing = songDao.getSongsByIds(imported.map { it.id }).associateBy { it.id }
            val merged = imported.map { track ->
                val old = existing[track.id]
                SongEntity.fromDomain(
                    track.copy(
                        isFavorite = old?.isFavorite ?: false,
                        playCount = old?.playCount ?: 0,
                        lastPlayedAt = old?.lastPlayedAt ?: 0L,
                    )
                )
            }
            songDao.upsertSongs(merged)
        }
        return imported.size
    }

    suspend fun cacheOnlineTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val existing = songDao.getSongsByIds(tracks.map { it.id }).associateBy { it.id }
        val merged = tracks.map { track ->
            val old = existing[track.id]
            val keepLocalFile = old?.localFilePath
            val resolvedSource = if (!keepLocalFile.isNullOrBlank()) SourceType.DOWNLOADED else track.sourceType
            SongEntity.fromDomain(
                track.copy(
                    localFilePath = keepLocalFile ?: track.localFilePath,
                    sourceType = resolvedSource,
                    isFavorite = old?.isFavorite ?: track.isFavorite,
                    playCount = old?.playCount ?: track.playCount,
                    lastPlayedAt = old?.lastPlayedAt ?: track.lastPlayedAt,
                )
            )
        }
        songDao.upsertSongs(merged)
    }

    suspend fun toggleFavorite(trackId: String) {
        val song = songDao.getSongById(trackId) ?: return
        songDao.setFavorite(trackId, !song.isFavorite)
    }

    suspend fun recordTrackPlayed(track: Track, positionMs: Long = 0L) {
        val now = System.currentTimeMillis()
        if (songDao.getSongById(track.id) == null) {
            songDao.upsertSong(SongEntity.fromDomain(track))
        }
        songDao.incrementPlayCount(track.id, now)
        historyAndQueueDao.upsertRecentlyPlayed(
            RecentlyPlayedEntity(trackId = track.id, playedAt = now, positionMs = positionMs)
        )
    }

    suspend fun updateTrackResumePosition(trackId: String, positionMs: Long) {
        historyAndQueueDao.upsertRecentlyPlayed(
            RecentlyPlayedEntity(
                trackId = trackId,
                playedAt = System.currentTimeMillis(),
                positionMs = positionMs,
            )
        )
    }

    suspend fun createPlaylist(name: String, description: String = "", trackIds: List<String> = emptyList()): String {
        val id = "pl_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        playlistDao.upsertPlaylist(
            PlaylistEntity(
                id = id,
                name = name.trim(),
                description = description.trim(),
                coverUri = null,
                createdAt = now,
                updatedAt = now,
            )
        )
        if (trackIds.isNotEmpty()) {
            playlistDao.replacePlaylistTrackOrder(id, trackIds, now)
        }
        return id
    }

    suspend fun updatePlaylistDetails(playlistId: String, name: String, description: String, coverUri: String?) {
        val existing = playlistDao.getPlaylistById(playlistId) ?: return
        playlistDao.upsertPlaylist(
            existing.copy(
                name = name.trim().ifBlank { existing.name },
                description = description.trim(),
                coverUri = coverUri ?: existing.coverUri,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun addTracksToPlaylist(playlistId: String, trackIds: List<String>) {
        if (trackIds.isEmpty()) return
        val existingRefs = playlistDao.getCrossRefsForPlaylist(playlistId)
        val existingSet = existingRefs.map { it.trackId }.toSet()
        var nextPos = (existingRefs.maxOfOrNull { it.position } ?: -1) + 1
        val now = System.currentTimeMillis()
        val newRefs = trackIds.filter { it !in existingSet }.map { tid ->
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = tid,
                position = nextPos++,
                addedAt = now,
            )
        }
        if (newRefs.isNotEmpty()) {
            playlistDao.insertPlaylistTracks(newRefs)
            playlistDao.getPlaylistById(playlistId)?.let { pl ->
                playlistDao.upsertPlaylist(pl.copy(updatedAt = now))
            }
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
        val remaining = playlistDao.getCrossRefsForPlaylist(playlistId).map { it.trackId }
        playlistDao.replacePlaylistTrackOrder(playlistId, remaining, System.currentTimeMillis())
    }

    suspend fun reorderPlaylistTracks(playlistId: String, orderedTrackIds: List<String>) {
        playlistDao.replacePlaylistTrackOrder(playlistId, orderedTrackIds, System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun saveQueue(queueTracks: List<Track>, currentIndex: Int, positionMs: Long) {
        val entities = queueTracks.mapIndexed { idx, track ->
            QueueItemEntity(
                position = idx,
                trackId = track.id,
                isCurrent = idx == currentIndex,
                resumePositionMs = if (idx == currentIndex) positionMs else 0L,
            )
        }
        historyAndQueueDao.replaceSavedQueue(entities)
    }

    suspend fun restoreSavedQueue(): Pair<List<Track>, Pair<Int, Long>> {
        val saved = historyAndQueueDao.getSavedQueue()
        if (saved.isEmpty()) return emptyList<Track>() to (0 to 0L)
        val songsMap = songDao.getSongsByIds(saved.map { it.trackId }).associate { it.id to it.toDomain() }
        val tracks = saved.mapNotNull { songsMap[it.trackId] }
        val currentIdx = saved.indexOfFirst { it.isCurrent }.coerceAtLeast(0).coerceAtMost((tracks.size - 1).coerceAtLeast(0))
        val posMs = saved.getOrNull(currentIdx)?.resumePositionMs ?: 0L
        return tracks to (currentIdx to posMs)
    }

    suspend fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            historyAndQueueDao.upsertSearchQuery(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() {
        historyAndQueueDao.clearSearchHistory()
    }

    suspend fun toggleFollowArtist(artist: Artist) {
        val current = followedArtistIds.first()
        if (artist.id in current) {
            historyAndQueueDao.unfollowArtist(artist.id)
        } else {
            historyAndQueueDao.followArtist(
                FollowedArtistEntity(
                    artistId = artist.id,
                    artistName = artist.name,
                    artworkUri = artist.artworkUri,
                    providerId = artist.providerId,
                    followedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun toggleSaveAlbum(album: Album) {
        val current = savedAlbumIds.first()
        if (album.id in current) {
            historyAndQueueDao.unsaveAlbum(album.id)
        } else {
            historyAndQueueDao.saveAlbum(
                SavedAlbumEntity(
                    albumId = album.id,
                    title = album.title,
                    artist = album.artist,
                    artworkUri = album.artworkUri,
                    providerId = album.providerId,
                    savedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun upsertDownloadRecord(record: DownloadRecord) {
        downloadDao.upsertDownload(DownloadEntity.fromDomain(record))
    }

    suspend fun markTrackDownloaded(trackId: String, localPath: String) {
        songDao.updateDownloadPath(trackId, localPath, SourceType.DOWNLOADED.name)
    }

    suspend fun clearTrackDownload(trackId: String) {
        downloadDao.deleteDownload(trackId)
        val song = songDao.getSongById(trackId)
        if (song != null && song.sourceType == SourceType.DOWNLOADED.name) {
            songDao.updateDownloadPath(trackId, null, SourceType.AUTH_STREAM.name)
        }
    }
}
