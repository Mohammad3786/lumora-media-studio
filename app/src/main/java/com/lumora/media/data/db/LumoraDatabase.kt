package com.lumora.media.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        PlaybackStateEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        RecentFileEntity::class,
        VaultItemEntity::class,
        DownloadItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LumoraDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playbackStateDao(): PlaybackStateDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun vaultDao(): VaultDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: LumoraDatabase? = null

        fun getInstance(context: Context): LumoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumoraDatabase::class.java,
                    "lumora.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
