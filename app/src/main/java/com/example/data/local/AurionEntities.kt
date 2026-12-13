package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val preferredLanguageCode: String = "en",
    val xpPoints: Int = 0,
    val streakDays: Int = 1,
    val lastActiveEpochDay: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val compositeId: String, // "$userId:$itemType:$itemId" prevents duplicates
    val userId: String,
    val itemId: String,
    val itemType: String, // "LESSON", "VIDEO", "LAB"
    val completed: Boolean = false,
    val quizScorePercent: Int = 0,
    val lastPositionMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val userId: String,
    val role: String, // "user" or "model"
    val text: String,
    val languageCode: String = "en",
    val isMistakeCorrection: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "mistake_logs")
data class MistakeLogEntity(
    @PrimaryKey val compositeId: String, // "$userId:$mistakeHash"
    val userId: String,
    val topic: String,
    val question: String,
    val userAnswer: String,
    val correctionSummary: String,
    val resolved: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val compositeId: String, // "$userId:$itemType:$itemId"
    val userId: String,
    val itemId: String,
    val itemType: String, // "LESSON", "VIDEO", "LAB", "TUTOR"
    val title: String,
    val subtitle: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val compositeId: String, // "$userId:$achievementId"
    val userId: String,
    val achievementId: String,
    val title: String,
    val description: String,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey val compositeId: String, // "$userId:$certId"
    val userId: String,
    val certId: String,
    val courseTitle: String,
    val recipientName: String,
    val scorePercent: Int,
    val issuedLabel: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
