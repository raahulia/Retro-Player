package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        RecentlyPlayedEntity::class,
        DownloadEntity::class,
        QueueItemEntity::class,
        SearchHistoryEntity::class,
        FollowedArtistEntity::class,
        SavedAlbumEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RetroDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyAndQueueDao(): HistoryAndQueueDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: RetroDatabase? = null

        fun getInstance(context: Context): RetroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RetroDatabase::class.java,
                    "retro_player.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
