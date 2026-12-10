package com.example.core.model

enum class SourceType(val badgeLabel: String) {
    LOCAL("LOCAL"),
    DOWNLOADED("OFFLINE"),
    AUTH_STREAM("AUTH STREAM"),
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One"),
}

enum class SortOrder(val label: String) {
    RECENTLY_ADDED("RECENTLY ADDED"),
    TITLE_ASC("TITLE A–Z"),
    ARTIST_ASC("ARTIST A–Z"),
    DURATION_DESC("DURATION"),
    MOST_PLAYED("MOST PLAYED"),
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

enum class ThemeModeOption(val label: String) {
    WARM_IVORY("WARM IVORY"),
    DARK_CHASSIS("DARK CHASSIS"),
    SYSTEM("SYSTEM AUTO"),
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String,
    val album: String,
    val albumId: String,
    val durationMs: Long,
    val artworkUri: String? = null,
    val playbackUri: String,
    val localFilePath: String? = null,
    val sourceType: SourceType = SourceType.LOCAL,
    val providerId: String = "local",
    val mimeType: String? = null,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val sizeBytes: Long = 0L,
    val folderPath: String = "",
    val genre: String = "",
    val year: Int = 0,
    val trackNumber: Int = 0,
    val isDownloadable: Boolean = false,
    val downloadUrl: String? = null,
    val licenseInfo: String? = null,
    val dateAddedSec: Long = 0L,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
) {
    val isOfflineAvailable: Boolean
        get() = sourceType == SourceType.LOCAL || sourceType == SourceType.DOWNLOADED || !localFilePath.isNullOrBlank()

    val formatLabel: String
        get() {
            val ext = mimeType?.substringAfterLast('/')?.uppercase()
                ?: playbackUri.substringAfterLast('.', "").take(4).uppercase()
            return when {
                ext.contains("FLAC") -> "FLAC"
                ext.contains("WAV") -> "WAV"
                ext.contains("OGG") || ext.contains("VORBIS") -> "OGG"
                ext.contains("MP4") || ext.contains("AAC") || ext.contains("M4A") -> "M4A"
                ext.contains("MPEG") || ext.contains("MP3") -> "MP3"
                ext.isNotBlank() -> ext
                else -> "AUDIO"
            }
        }
}

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String,
    val artworkUri: String? = null,
    val year: Int = 0,
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val sourceType: SourceType = SourceType.LOCAL,
    val providerId: String = "local",
    val isSaved: Boolean = false,
)

data class Artist(
    val id: String,
    val name: String,
    val artworkUri: String? = null,
    val genre: String = "",
    val bio: String = "",
    val trackCount: Int = 0,
    val albumCount: Int = 0,
    val sourceType: SourceType = SourceType.LOCAL,
    val providerId: String = "local",
    val isFollowed: Boolean = false,
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverUri: String? = null,
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val sourceType: SourceType = SourceType.LOCAL,
    val providerId: String = "local",
    val isCurated: Boolean = false,
    val updatedAt: Long = 0L,
)

data class DownloadRecord(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val providerId: String,
    val sourceUrl: String,
    val destinationPath: String,
    val artworkUri: String? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val updatedAt: Long = 0L,
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AudioOutputInfo(
    val deviceName: String = "Speaker",
    val sampleRateLabel: String = "48 KHZ",
    val isExternalDacOrHeadset: Boolean = false,
)

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatTotalHoursMinutes(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    if (gb >= 1.0) return String.format(java.util.Locale.US, "%.1f GB", gb)
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.0f MB", mb)
    else String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
}
