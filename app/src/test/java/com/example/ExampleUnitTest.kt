package com.example

import com.example.core.model.DownloadRecord
import com.example.core.model.DownloadStatus
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.core.model.formatBytes
import com.example.core.model.formatDuration
import com.example.onlineproviders.JamendoHeaders
import com.example.onlineproviders.JamendoResponse
import com.example.onlineproviders.JamendoTrackDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun trackFormatAndOfflineFlagsWorkAccurately() {
        val localFlac = Track(
            id = "local_1",
            title = "Midnight Brass",
            artist = "Studio Unit",
            artistId = "a1",
            album = "Tape 01",
            albumId = "al1",
            durationMs = 195_000L,
            playbackUri = "content://media/external/audio/media/1",
            sourceType = SourceType.LOCAL,
            mimeType = "audio/flac",
        )
        assertEquals("FLAC", localFlac.formatLabel)
        assertTrue(localFlac.isOfflineAvailable)

        val remoteStream = localFlac.copy(
            id = "jamendo_track_5",
            sourceType = SourceType.AUTH_STREAM,
            localFilePath = null,
            mimeType = "audio/mpeg",
        )
        assertEquals("MP3", remoteStream.formatLabel)
        assertFalse(remoteStream.isOfflineAvailable)
    }

    @Test
    fun durationAndByteFormattingAreDeterministic() {
        assertEquals("03:15", formatDuration(195_000L))
        assertEquals("1:01:05", formatDuration(3_665_000L))
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("5 MB", formatBytes(5L * 1024L * 1024L))
    }

    @Test
    fun downloadProgressCalculationClampsCleanly() {
        val record = DownloadRecord(
            trackId = "t1",
            title = "Track",
            artist = "Artist",
            album = "Album",
            providerId = "jamendo",
            sourceUrl = "https://example.com/a.mp3",
            destinationPath = "/tmp/a.mp3",
            bytesDownloaded = 250L,
            totalBytes = 1000L,
            status = DownloadStatus.DOWNLOADING,
        )
        assertEquals(0.25f, record.progressFraction, 0.001f)
    }

    @Test
    fun jamendoResponseJsonParsesViaMoshi() {
        val json = """
            {
              "headers": {"status": "success", "code": 0, "error_message": ""},
              "results": [
                {
                  "id": "9912",
                  "name": "Tape Echoes",
                  "duration": 182,
                  "artist_id": "44",
                  "artist_name": "Analog Trio",
                  "album_id": "77",
                  "album_name": "Reel Two",
                  "audio": "https://cdn.example.org/9912.mp3",
                  "audiodownload": "https://cdn.example.org/9912-dl.mp3",
                  "audiodownload_allowed": true
                }
              ]
            }
        """.trimIndent()

        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val type = Types.newParameterizedType(JamendoResponse::class.java, JamendoTrackDto::class.java)
        val adapter = moshi.adapter<JamendoResponse<JamendoTrackDto>>(type)
        val parsed = adapter.fromJson(json)!!

        assertEquals(0, parsed.headers?.code)
        assertEquals(1, parsed.results.size)
        assertEquals("Tape Echoes", parsed.results.first().name)
        assertTrue(parsed.results.first().audioDownloadAllowed)
    }
}
