package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.database.PlaylistEntity
import com.example.database.QueueItemEntity
import com.example.database.RetroDatabase
import com.example.database.SongEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RetroDatabaseAndProviderTest {

    private lateinit var db: RetroDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RetroDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomPersistsSongsFavoritesPlaylistsAndQueueOrder() = runTest {
        val songDao = db.songDao()
        val playlistDao = db.playlistDao()
        val queueDao = db.historyAndQueueDao()

        val t1 = Track(
            id = "local_1",
            title = "Track One",
            artist = "Artist A",
            artistId = "art_a",
            album = "Album X",
            albumId = "alb_x",
            durationMs = 120_000L,
            playbackUri = "content://media/external/audio/media/1",
            sourceType = SourceType.LOCAL,
        )
        val t2 = t1.copy(id = "local_2", title = "Track Two", playbackUri = "content://media/external/audio/media/2")

        songDao.upsertSongs(listOf(SongEntity.fromDomain(t1), SongEntity.fromDomain(t2)))
        songDao.setFavorite("local_2", true)

        val favorites = songDao.observeFavorites().first()
        assertEquals(1, favorites.size)
        assertEquals("local_2", favorites.first().id)

        playlistDao.upsertPlaylist(
            PlaylistEntity(
                id = "pl_1",
                name = "Evening Tape",
                description = "Chill local tracks",
                coverUri = null,
                createdAt = 100L,
                updatedAt = 100L,
            )
        )
        playlistDao.replacePlaylistTrackOrder("pl_1", listOf("local_2", "local_1"), 200L)

        val playlistTracks = playlistDao.observePlaylistTracks("pl_1").first()
        assertEquals(listOf("local_2", "local_1"), playlistTracks.map { it.id })

        queueDao.replaceSavedQueue(
            listOf(
                QueueItemEntity(position = 0, trackId = "local_1", isCurrent = false, resumePositionMs = 0L),
                QueueItemEntity(position = 1, trackId = "local_2", isCurrent = true, resumePositionMs = 45_000L),
            )
        )
        val savedQueue = queueDao.getSavedQueue()
        assertEquals(2, savedQueue.size)
        assertTrue(savedQueue[1].isCurrent)
        assertEquals(45_000L, savedQueue[1].resumePositionMs)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test
    fun carConnectionSafeguardExecutesNormalBackgroundTasksWhenProviderAbsent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        RetroPlayerApplication.configureMedia3CarProviderSafeguard(context)
        val latch = java.util.concurrent.CountDownLatch(1)
        androidx.media3.common.util.BackgroundExecutor.get().execute {
            latch.countDown()
        }
        assertTrue(latch.await(2, java.util.concurrent.TimeUnit.SECONDS))
    }
}
