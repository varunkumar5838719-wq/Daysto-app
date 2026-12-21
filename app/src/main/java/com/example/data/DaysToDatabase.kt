package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CountdownEntity::class,
        ChecklistItemEntity::class,
        ProfileEntity::class,
        JournalEntryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class DaysToDatabase : RoomDatabase() {
    abstract fun countdownDao(): CountdownDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun profileDao(): ProfileDao
    abstract fun journalDao(): JournalDao

    companion object {
        @Volatile
        private var INSTANCE: DaysToDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE countdowns ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE countdowns ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE countdowns ADD COLUMN remindersEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS journal_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        countdownId INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        photoPath TEXT,
                        createdAtMillis INTEGER NOT NULL,
                        FOREIGN KEY(countdownId) REFERENCES countdowns(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_journal_entries_countdownId ON journal_entries(countdownId)"
                )
            }
        }

        fun getInstance(context: Context): DaysToDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaysToDatabase::class.java,
                    "daysto.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
