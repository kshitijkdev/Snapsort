package dev.kshitijk.snapsort.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScreenshotEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun screenshotDao(): ScreenshotDao

    companion object {
        val migration1To2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE screenshots ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE screenshots ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        val migration2To3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                for (field in listOf("labels", "qr", "digest", "signature", "collections")) {
                    db.execSQL("ALTER TABLE screenshots ADD COLUMN $field TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL("ALTER TABLE screenshots ADD COLUMN reminder INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "snapsort_database"
                )
                    .addMigrations(migration1To2, migration2To3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
