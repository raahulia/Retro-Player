package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.DownloadRecord
import com.example.core.model.DownloadStatus
import com.example.core.model.Playlist
import com.example.core.model.SourceType
import com.example.core.model.Track

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String,
    val album: String,
    val albumId: String,
    val durationMs: Long,
    val artworkUri: String?,
    val playbackUri: String,
    val localFilePath: String?,
    val sourceType: String,
    val providerId: String,
    val mimeType: String?,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val sizeBytes: Long,
    val folderPath: String,
    val genre: String,
    val year: Int,
    val trackNumber: Int,
    val isDownloadable: Boolean,
    val downloadUrl: String?,
    val licenseInfo: String?,
    val dateAddedSec: Long,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        artworkUri = artworkUri,
        playbackUri = playbackUri,
        localFilePath = localFilePath,
        sourceType = runCatching { SourceType.valueOf(sourceType) }.getOrDefault(SourceType.LOCAL),
        providerId = providerId,
        mimeType = mimeType,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz,
        sizeBytes = sizeBytes,
        folderPath = folderPath,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        isDownloadable = isDownloadable,
        downloadUrl = downloadUrl,
        licenseInfo = licenseInfo,
        dateAddedSec = dateAddedSec,
        isFavorite = isFavorite,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
    )

    companion object {
        fun fromDomain(track: Track): SongEntity = SongEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            artistId = track.artistId,
            album = track.album,
            albumId = track.albumId,
            durationMs = track.durationMs,
            artworkUri = track.artworkUri,
            playbackUri = track.playbackUri,
            localFilePath = track.localFilePath,
            sourceType = track.sourceType.name,
            providerId = track.providerId,
            mimeType = track.mimeType,
            bitrateKbps = track.bitrateKbps,
            sampleRateHz = track.sampleRateHz,
            sizeBytes = track.sizeBytes,
            folderPath = track.folderPath,
            genre = track.genre,
            year = track.year,
            trackNumber = track.trackNumber,
            isDownloadable = track.isDownloadable,
            downloadUrl = track.downloadUrl,
            licenseInfo = track.licenseInfo,
            dateAddedSec = track.dateAddedSec,
            isFavorite = track.isFavorite,
            playCount = track.playCount,
            lastPlayedAt = track.lastPlayedAt,
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain(trackCount: Int = 0, totalDurationMs: Long = 0L): Playlist = Playlist(
        id = id,
        name = name,
        description = description,
        coverUri = coverUri,
        trackCount = trackCount,
        totalDurationMs = totalDurationMs,
        sourceType = SourceType.LOCAL,
        providerId = "local",
        isCurated = false,
        updatedAt = updatedAt,
    )
}

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId"), Index("trackId")],
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val addedAt: Long,
)

@Entity(tableName = "recently_played")
data class RecentlyPlayedEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long,
    val positionMs: Long,
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val providerId: String,
    val sourceUrl: String,
    val destinationPath: String,
    val artworkUri: String?,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: String,
    val errorMessage: String?,
    val updatedAt: Long,
) {
    fun toDomain(): DownloadRecord = DownloadRecord(
        trackId = trackId,
        title = title,
        artist = artist,
        album = album,
        providerId = providerId,
        sourceUrl = sourceUrl,
        destinationPath = destinationPath,
        artworkUri = artworkUri,
        bytesDownloaded = bytesDownloaded,
        totalBytes = totalBytes,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED),
        errorMessage = errorMessage,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(record: DownloadRecord): DownloadEntity = DownloadEntity(
            trackId = record.trackId,
            title = record.title,
            artist = record.artist,
            album = record.album,
            providerId = record.providerId,
            sourceUrl = record.sourceUrl,
            destinationPath = record.destinationPath,
            artworkUri = record.artworkUri,
            bytesDownloaded = record.bytesDownloaded,
            totalBytes = record.totalBytes,
            status = record.status.name,
            errorMessage = record.errorMessage,
            updatedAt = record.updatedAt,
        )
    }
}

@Entity(tableName = "queue_items")
data class QueueItemEntity(
    @PrimaryKey val position: Int,
    val trackId: String,
    val isCurrent: Boolean,
    val resumePositionMs: Long,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val artistId: String,
    val artistName: String,
    val artworkUri: String?,
    val providerId: String,
    val followedAt: Long,
)

@Entity(tableName = "saved_albums")
data class SavedAlbumEntity(
    @PrimaryKey val albumId: String,
    val title: String,
    val artist: String,
    val artworkUri: String?,
    val providerId: String,
    val savedAt: Long,
)
