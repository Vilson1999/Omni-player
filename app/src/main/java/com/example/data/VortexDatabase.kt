package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        BookmarkEntity::class,
        LinkedFolderEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class VortexDatabase : RoomDatabase() {
    abstract fun vortexDao(): VortexDao

    companion object {
        @Volatile
        private var instance: VortexDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN originalFileName TEXT")
                db.execSQL("ALTER TABLE media_items ADD COLUMN originalFolderName TEXT")
            }
        }

        fun getInstance(context: Context): VortexDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VortexDatabase::class.java,
                    "vortex_play.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
