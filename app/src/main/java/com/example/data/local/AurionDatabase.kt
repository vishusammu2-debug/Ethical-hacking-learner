package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        LearningProgressEntity::class,
        ChatMessageEntity::class,
        MistakeLogEntity::class,
        BookmarkEntity::class,
        AchievementEntity::class,
        CertificateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AurionDatabase : RoomDatabase() {
    abstract fun aurionDao(): AurionDao

    companion object {
        @Volatile
        private var INSTANCE: AurionDatabase? = null

        // Explicit schema migration example preserved for future versions (never destructive!)
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future schema additions go here while preserving existing user data.
            }
        }

        fun getInstance(context: Context): AurionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AurionDatabase::class.java,
                    "aurion_cyber_academy.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
