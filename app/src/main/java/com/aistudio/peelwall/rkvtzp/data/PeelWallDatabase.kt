package com.aistudio.peelwall.rkvtzp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StickerRecord::class],
    version = 2,
    exportSchema = false
)
abstract class PeelWallDatabase : RoomDatabase() {
    abstract fun stickerDao(): StickerDao

    companion object {
        @Volatile
        private var INSTANCE: PeelWallDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stickers ADD COLUMN appPackage TEXT")
                db.execSQL("ALTER TABLE stickers ADD COLUMN scale REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE stickers ADD COLUMN photoPath TEXT")
                db.execSQL("ALTER TABLE stickers ADD COLUMN cutoutPhotoPath TEXT")
                db.execSQL("ALTER TABLE stickers ADD COLUMN useCutout INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE stickers ADD COLUMN voicePath TEXT")
                db.execSQL("ALTER TABLE stickers ADD COLUMN voiceDurationMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): PeelWallDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PeelWallDatabase::class.java,
                    "peelwall.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
