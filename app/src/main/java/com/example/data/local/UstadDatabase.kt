package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AppPreferences
import com.example.model.DigitalBook
import com.example.model.DigitalChapter
import com.example.model.GeneratedPaper
import com.example.model.MockTestAttempt
import com.example.model.StudyNote

@Database(
    entities = [
        AppPreferences::class,
        DigitalBook::class,
        DigitalChapter::class,
        GeneratedPaper::class,
        StudyNote::class,
        MockTestAttempt::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(UstadTypeConverters::class)
abstract class UstadDatabase : RoomDatabase() {
    abstract fun ustadDao(): UstadDao

    companion object {
        @Volatile
        private var INSTANCE: UstadDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN localPdfPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE books ADD COLUMN pdfPageCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): UstadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UstadDatabase::class.java,
                    "ustad_local_db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
