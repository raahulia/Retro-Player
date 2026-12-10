package com.example.downloads

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import com.example.core.model.DownloadRecord
import com.example.core.model.DownloadStatus
import com.example.core.model.Track
import com.example.data.MusicRepository
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class StorageMetrics(
    val totalDeviceBytes: Long = 0L,
    val freeDeviceBytes: Long = 0L,
    val localAudioBytes: Long = 0L,
    val downloadedAudioBytes: Long = 0L,
    val cacheBytes: Long = 0L,
)

class RetroDownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val musicRepository: MusicRepository,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private fun downloadsDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "retro_downloads").apply { mkdirs() }
    }

    suspend fun computeStorageMetrics(): StorageMetrics = withContext(Dispatchers.IO) {
        val dir = downloadsDir()
        val statFs = runCatching { StatFs(dir.absolutePath) }.getOrNull()
        val total = statFs?.totalBytes ?: 0L
        val free = statFs?.availableBytes ?: 0L
        val allTracks = musicRepository.allSongs.first()
        val localBytes = allTracks.filter { it.sourceType == com.example.core.model.SourceType.LOCAL }
            .sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val dlBytes = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }?.sumOf { it.length() } ?: 0L
        val cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        StorageMetrics(
            totalDeviceBytes = total,
            freeDeviceBytes = free,
            localAudioBytes = localBytes,
            downloadedAudioBytes = dlBytes,
            cacheBytes = cacheBytes,
        )
    }

    fun enqueueDownload(track: Track) {
        val url = track.downloadUrl?.takeIf { track.isDownloadable && it.startsWith("https://") } ?: return
        if (activeJobs[track.id]?.isActive == true) return

        val safeId = track.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val ext = track.formatLabel.lowercase().takeIf { it in setOf("mp3", "flac", "ogg", "m4a", "wav") } ?: "mp3"
        val destFile = File(downloadsDir(), "$safeId.$ext")

        val job = scope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.offlineMode) {
                saveError(track, url, destFile.absolutePath, "Offline Mode is enabled.")
                return@launch
            }
            if (prefs.wifiOnlyDownloads && !isWifiOrEthernetConnected()) {
                saveError(track, url, destFile.absolutePath, "Waiting for Wi-Fi (Wi-Fi only downloads enabled).")
                return@launch
            }

            val stat = runCatching { StatFs(downloadsDir().absolutePath) }.getOrNull()
            if (stat != null && stat.availableBytes < 25L * 1024L * 1024L) {
                saveError(track, url, destFile.absolutePath, "Insufficient storage space (< 25 MB free).")
                return@launch
            }

            performHttpDownload(track, url, destFile)
        }
        activeJobs[track.id] = job
    }

    private suspend fun performHttpDownload(track: Track, url: String, destFile: File) {
        val partFile = File(destFile.parentFile, "${destFile.name}.part")
        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        musicRepository.upsertDownloadRecord(
            DownloadRecord(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                providerId = track.providerId,
                sourceUrl = url,
                destinationPath = destFile.absolutePath,
                artworkUri = track.artworkUri,
                bytesDownloaded = existingBytes,
                totalBytes = track.sizeBytes,
                status = DownloadStatus.DOWNLOADING,
                updatedAt = System.currentTimeMillis(),
            )
        )

        try {
            val reqBuilder = Request.Builder().url(url)
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }
            val response = okHttpClient.newCall(reqBuilder.build()).execute()
            response.use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    saveError(track, url, destFile.absolutePath, "HTTP ${resp.code} from provider.")
                    return
                }
                val appendMode = resp.code == 206 && existingBytes > 0L
                val body = resp.body ?: run {
                    saveError(track, url, destFile.absolutePath, "Empty download response.")
                    return
                }
                val contentLength = body.contentLength().coerceAtLeast(0L)
                val totalBytes = if (appendMode && contentLength > 0L) existingBytes + contentLength else contentLength

                var downloaded = if (appendMode) existingBytes else 0L
                var lastSavedBytes = downloaded

                body.byteStream().use { input ->
                    FileOutputStream(partFile, appendMode).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded - lastSavedBytes >= 131_072L) {
                                lastSavedBytes = downloaded
                                musicRepository.upsertDownloadRecord(
                                    DownloadRecord(
                                        trackId = track.id,
                                        title = track.title,
                                        artist = track.artist,
                                        album = track.album,
                                        providerId = track.providerId,
                                        sourceUrl = url,
                                        destinationPath = destFile.absolutePath,
                                        artworkUri = track.artworkUri,
                                        bytesDownloaded = downloaded,
                                        totalBytes = totalBytes,
                                        status = DownloadStatus.DOWNLOADING,
                                        updatedAt = System.currentTimeMillis(),
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (destFile.exists()) destFile.delete()
                partFile.renameTo(destFile)

                musicRepository.markTrackDownloaded(track.id, destFile.absolutePath)
                musicRepository.upsertDownloadRecord(
                    DownloadRecord(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        providerId = track.providerId,
                        sourceUrl = url,
                        destinationPath = destFile.absolutePath,
                        artworkUri = track.artworkUri,
                        bytesDownloaded = destFile.length(),
                        totalBytes = destFile.length(),
                        status = DownloadStatus.COMPLETED,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            saveError(track, url, destFile.absolutePath, t.localizedMessage ?: "Download interrupted.")
        } finally {
            activeJobs.remove(track.id)
        }
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            val existing = musicRepository.downloads.first().firstOrNull { it.trackId == trackId } ?: return@launch
            if (existing.status == DownloadStatus.DOWNLOADING || existing.status == DownloadStatus.QUEUED) {
                musicRepository.upsertDownloadRecord(
                    existing.copy(status = DownloadStatus.PAUSED, updatedAt = System.currentTimeMillis())
                )
            }
        }
    }

    fun resumeDownload(record: DownloadRecord) {
        scope.launch {
            val track = musicRepository.allSongs.first().firstOrNull { it.id == record.trackId }
                ?: Track(
                    id = record.trackId,
                    title = record.title,
                    artist = record.artist,
                    artistId = "",
                    album = record.album,
                    albumId = "",
                    durationMs = 0L,
                    artworkUri = record.artworkUri,
                    playbackUri = record.sourceUrl,
                    providerId = record.providerId,
                    isDownloadable = true,
                    downloadUrl = record.sourceUrl,
                )
            enqueueDownload(track)
        }
    }

    fun removeDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            val record = musicRepository.downloads.first().firstOrNull { it.trackId == trackId }
            if (record != null) {
                runCatching {
                    File(record.destinationPath).delete()
                    File("${record.destinationPath}.part").delete()
                }
            }
            musicRepository.clearTrackDownload(trackId)
        }
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        context.cacheDir.walkTopDown().forEach { file ->
            if (file.isFile) {
                val len = file.length()
                if (file.delete()) cleared += len
            }
        }
        cleared
    }

    private suspend fun saveError(track: Track, url: String, path: String, message: String) {
        musicRepository.upsertDownloadRecord(
            DownloadRecord(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                providerId = track.providerId,
                sourceUrl = url,
                destinationPath = path,
                artworkUri = track.artworkUri,
                bytesDownloaded = 0L,
                totalBytes = track.sizeBytes,
                status = DownloadStatus.FAILED,
                errorMessage = message,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    private fun isWifiOrEthernetConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
