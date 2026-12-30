package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        BookmarkEntity::class,
        LinkedFolderEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class VortexDatabase : RoomDatabase() {
    abstract fun vortexDao(): VortexDao

    companion object {
        @Volatile
        private var instance: VortexDatabase? = null

        fun getInstance(context: Context): VortexDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VortexDatabase::class.java,
                    "vortex_play.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
