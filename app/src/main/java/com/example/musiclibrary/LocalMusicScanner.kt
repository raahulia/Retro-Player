package com.example.musiclibrary

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.core.model.SourceType
import com.example.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class LocalMusicScanner(private val context: Context) {

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("mp3", "wav", "flac", "aac", "m4a", "ogg", "opus")

        fun requiredAudioPermission(): String {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        }
    }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            requiredAudioPermission(),
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun scanMediaStore(excludedFolders: Set<String>): List<Track> = withContext(Dispatchers.IO) {
        if (!hasAudioPermission()) return@withContext emptyList()

        val tracks = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ARTIST_ID)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 1000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else {
                    -1
                }

                val albumArtBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                    val artistRaw = cursor.getString(artistCol)
                    val artist = if (artistRaw.isNullOrBlank() || artistRaw == "<unknown>") "Unknown Artist" else artistRaw
                    val artistId = "local_artist_${cursor.getLong(artistIdCol)}"
                    val albumRaw = cursor.getString(albumCol)
                    val album = if (albumRaw.isNullOrBlank() || albumRaw == "<unknown>") "Single / Unknown Album" else albumRaw
                    val albumLongId = cursor.getLong(albumIdCol)
                    val albumId = "local_album_$albumLongId"
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val mimeType = cursor.getString(mimeCol)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val trackNum = cursor.getInt(trackCol) % 1000
                    val year = cursor.getInt(yearCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val folderPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        rawPath.trimEnd('/').ifBlank { "Internal Audio" }
                    } else {
                        rawPath.substringBeforeLast('/', "Internal Audio")
                    }

                    if (folderPath in excludedFolders) continue

                    val genre = if (genreCol >= 0) cursor.getString(genreCol).orEmpty() else ""
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                    val artUri = if (albumLongId > 0L) ContentUris.withAppendedId(albumArtBase, albumLongId).toString() else null

                    tracks += Track(
                        id = "local_$mediaId",
                        title = title,
                        artist = artist,
                        artistId = artistId,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        artworkUri = artUri,
                        playbackUri = contentUri.toString(),
                        localFilePath = rawPath.ifBlank { contentUri.toString() },
                        sourceType = SourceType.LOCAL,
                        providerId = "local",
                        mimeType = mimeType,
                        sizeBytes = sizeBytes,
                        folderPath = folderPath,
                        genre = genre,
                        year = year,
                        trackNumber = trackNum,
                        isDownloadable = false,
                        dateAddedSec = dateAdded,
                    )
                }
            }
        }
        tracks
    }

    suspend fun importAudioDocuments(uris: List<Uri>): List<Track> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Track>()
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            extractTrackFromUri(uri, folderLabel = "Imported Files")?.let { result += it }
        }
        result
    }

    suspend fun scanSafTree(treeUri: Uri, excludedFolders: Set<String>): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext emptyList()
        val collected = mutableListOf<Track>()
        traverseTree(treeUri, rootDocId, rootDocId.substringAfterLast(':').ifBlank { "Selected Folder" }, excludedFolders, collected)
        collected
    }

    private fun traverseTree(
        treeUri: Uri,
        parentDocId: String,
        folderName: String,
        excludedFolders: Set<String>,
        out: MutableList<Track>,
    ) {
        if (folderName in excludedFolders) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val docIdCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

                while (cursor.moveToNext()) {
                    val docId = cursor.getString(docIdCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        traverseTree(treeUri, docId, "$folderName/$displayName", excludedFolders, out)
                    } else {
                        val ext = displayName.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || ext in SUPPORTED_EXTENSIONS) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            extractTrackFromUri(docUri, folderName, displayName, mime)?.let { out += it }
                        }
                    }
                }
            }
        }
    }

    fun extractTrackFromUri(
        uri: Uri,
        folderLabel: String,
        fallbackName: String? = null,
        fallbackMime: String? = null,
    ): Track? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: fallbackName?.substringBeforeLast('.')
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Imported Audio"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Imported Tracks"
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val bitrateKbps = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull() ?: 0) / 1000
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.take(4)?.toIntOrNull() ?: 0
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty()
            val trackNum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.toIntOrNull() ?: 0
            val mimeType = fallbackMime
                ?: context.contentResolver.getType(uri)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)

            val uriHash = sha256Short(uri.toString())
            val artFile = cacheEmbeddedArtwork(uriHash, retriever.embeddedPicture)
            val artistKey = "local_artist_${sha256Short(artist.lowercase())}"
            val albumKey = "local_album_${sha256Short("${artist.lowercase()}|${album.lowercase()}")}"

            Track(
                id = "saf_$uriHash",
                title = title,
                artist = artist,
                artistId = artistKey,
                album = album,
                albumId = albumKey,
                durationMs = durationMs,
                artworkUri = artFile?.toURI()?.toString(),
                playbackUri = uri.toString(),
                localFilePath = uri.toString(),
                sourceType = SourceType.LOCAL,
                providerId = "local",
                mimeType = mimeType,
                bitrateKbps = bitrateKbps,
                folderPath = folderLabel,
                genre = genre,
                year = year,
                trackNumber = trackNum,
                isDownloadable = false,
                dateAddedSec = System.currentTimeMillis() / 1000L,
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun cacheEmbeddedArtwork(key: String, bytes: ByteArray?): File? {
        if (bytes == null || bytes.isEmpty()) return null
        val dir = File(context.cacheDir, "artwork").apply { mkdirs() }
        val file = File(dir, "$key.jpg")
        if (!file.exists()) {
            runCatching { file.writeBytes(bytes) }
        }
        return if (file.exists()) file else null
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
