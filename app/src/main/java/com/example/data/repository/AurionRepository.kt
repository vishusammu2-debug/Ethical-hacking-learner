package com.example.data.repository

import android.content.Context
import com.example.data.local.AchievementEntity
import com.example.data.local.AurionDao
import com.example.data.local.AurionDatabase
import com.example.data.local.AurionPreferences
import com.example.data.local.AurionSettingsState
import com.example.data.local.BookmarkEntity
import com.example.data.local.CertificateEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LearningProgressEntity
import com.example.data.local.MistakeLogEntity
import com.example.data.local.UserProfileEntity
import com.example.data.remote.FirestoreSyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AurionRepository(
    private val dao: AurionDao,
    val preferences: AurionPreferences,
    private val remoteSync: FirestoreSyncRepository
) {
    constructor(context: Context) : this(
        dao = AurionDatabase.getInstance(context).aurionDao(),
        preferences = AurionPreferences(context),
        remoteSync = FirestoreSyncRepository(context)
    )

    val settingsFlow: Flow<AurionSettingsState> = preferences.settingsFlow

    fun observeProfile(uid: String): Flow<UserProfileEntity?> = dao.observeProfile(uid)
    fun observeProgress(uid: String): Flow<List<LearningProgressEntity>> = dao.observeProgress(uid)
    fun observeBookmarks(uid: String): Flow<List<BookmarkEntity>> = dao.observeBookmarks(uid)
    fun observeMistakes(uid: String): Flow<List<MistakeLogEntity>> = dao.observeMistakes(uid)
    fun observeAchievements(uid: String): Flow<List<AchievementEntity>> = dao.observeAchievements(uid)
    fun observeCertificates(uid: String): Flow<List<CertificateEntity>> = dao.observeCertificates(uid)
    fun observeChatSession(uid: String, sessionId: String): Flow<List<ChatMessageEntity>> =
        dao.observeChatSession(uid, sessionId)
    fun observeChatSessionIds(uid: String): Flow<List<String>> = dao.observeChatSessionIds(uid)

    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String,
        email: String,
        phoneNumber: String? = null,
        phoneVerified: Boolean = false
    ) {
        val existing = dao.getProfileOnce(uid)
        val todayEpochDay = System.currentTimeMillis() / 86_400_000L
        val settings = preferences.settingsFlow.first()

        val profile = if (existing == null) {
            UserProfileEntity(
                uid = uid,
                displayName = displayName.ifBlank { "AURION Learner" },
                email = email,
                phoneNumber = phoneNumber.orEmpty(),
                phoneVerified = phoneVerified,
                preferredLanguageCode = settings.selectedLanguageCode,
                xpPoints = 25,
                streakDays = 1,
                lastActiveEpochDay = todayEpochDay
            )
        } else {
            val newStreak = when {
                existing.lastActiveEpochDay == todayEpochDay -> existing.streakDays
                existing.lastActiveEpochDay == todayEpochDay - 1L -> existing.streakDays + 1
                else -> 1
            }
            existing.copy(
                displayName = displayName.ifBlank { existing.displayName },
                email = email.ifBlank { existing.email },
                phoneNumber = phoneNumber?.takeIf { it.isNotBlank() } ?: existing.phoneNumber,
                phoneVerified = existing.phoneVerified || phoneVerified,
                streakDays = newStreak,
                lastActiveEpochDay = todayEpochDay,
                updatedAtMs = System.currentTimeMillis()
            )
        }

        dao.upsertProfile(profile)
        unlockAchievement(
            uid = uid,
            achievementId = "first_login",
            title = "Cyber Sentinel Activated",
            description = "Joined AURION — Made in India AI Cybersecurity Academy"
        )
        safeCloudProfileSync(profile)
    }

    suspend fun updateDisplayName(uid: String, newName: String) {
        val trimmed = newName.trim().take(80)
        if (trimmed.isEmpty()) return
        val current = dao.getProfileOnce(uid) ?: return
        val updated = current.copy(displayName = trimmed, updatedAtMs = System.currentTimeMillis())
        dao.upsertProfile(updated)
        safeCloudProfileSync(updated)
    }

    suspend fun updateVerifiedIndianPhone(uid: String, formattedPhone: String, verified: Boolean) {
        val current = dao.getProfileOnce(uid) ?: return
        val updated = current.copy(
            phoneNumber = formattedPhone,
            phoneVerified = verified,
            xpPoints = if (verified && !current.phoneVerified) current.xpPoints + 50 else current.xpPoints,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        if (verified) {
            unlockAchievement(
                uid = uid,
                achievementId = "phone_verified",
                title = "2FA Guardian",
                description = "Verified Indian +91 mobile number for account protection"
            )
        }
        safeCloudProfileSync(updated)
    }

    suspend fun recordVideoPosition(uid: String, videoId: String, positionMs: Long, completed: Boolean) {
        val compositeId = "$uid:VIDEO:$videoId"
        val prev = dao.getProgressById(compositeId)
        val isNowCompleted = (prev?.completed == true) || completed
        val updated = LearningProgressEntity(
            compositeId = compositeId,
            userId = uid,
            itemId = videoId,
            itemType = "VIDEO",
            completed = isNowCompleted,
            quizScorePercent = prev?.quizScorePercent ?: 0,
            lastPositionMs = positionMs.coerceAtLeast(0L),
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertProgress(updated)
        if (isNowCompleted && prev?.completed != true) {
            awardXp(uid, 40)
            unlockAchievement(
                uid = uid,
                achievementId = "first_video",
                title = "Theory Explorer",
                description = "Completed your first Video Theory module"
            )
        }
        remoteSync.syncProgressRecord(videoId, "VIDEO", isNowCompleted, updated.quizScorePercent, updated.lastPositionMs)
    }

    suspend fun recordLessonOrQuizCompletion(
        uid: String,
        itemId: String,
        itemType: String,
        scorePercent: Int,
        completed: Boolean = true
    ) {
        val compositeId = "$uid:$itemType:$itemId"
        val prev = dao.getProgressById(compositeId)
        val bestScore = maxOf(prev?.quizScorePercent ?: 0, scorePercent.coerceIn(0, 100))
        val isNowCompleted = (prev?.completed == true) || completed
        val updated = LearningProgressEntity(
            compositeId = compositeId,
            userId = uid,
            itemId = itemId,
            itemType = itemType,
            completed = isNowCompleted,
            quizScorePercent = bestScore,
            lastPositionMs = prev?.lastPositionMs ?: 0L,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertProgress(updated)
        if (prev?.completed != true && isNowCompleted) {
            awardXp(uid, if (itemType == "LAB") 75 else 50)
        }
        checkMilestoneAchievementsAndCertificates(uid)
        remoteSync.syncProgressRecord(itemId, itemType, isNowCompleted, bestScore, updated.lastPositionMs)
    }

    suspend fun toggleBookmark(uid: String, itemId: String, itemType: String, title: String, subtitle: String) {
        val compositeId = "$uid:$itemType:$itemId"
        val current = dao.observeBookmarks(uid).first().firstOrNull { it.compositeId == compositeId }
        if (current != null) {
            dao.deleteBookmark(compositeId)
            remoteSync.deleteBookmark(itemId, itemType)
        } else {
            val entity = BookmarkEntity(
                compositeId = compositeId,
                userId = uid,
                itemId = itemId,
                itemType = itemType,
                title = title,
                subtitle = subtitle
            )
            dao.upsertBookmark(entity)
            remoteSync.syncBookmark(itemId, itemType, title, subtitle)
        }
    }

    suspend fun logMistake(
        uid: String,
        topic: String,
        question: String,
        userAnswer: String,
        correctionSummary: String,
        resolved: Boolean = false
    ) {
        val safeHash = (topic + question).hashCode().toUInt().toString(16)
        val compositeId = "${uid}_$safeHash"
        val entity = MistakeLogEntity(
            compositeId = compositeId,
            userId = uid,
            topic = topic,
            question = question,
            userAnswer = userAnswer,
            correctionSummary = correctionSummary,
            resolved = resolved
        )
        dao.upsertMistake(entity)
        remoteSync.syncMistake(compositeId, topic, question, userAnswer, correctionSummary, resolved)
    }

    suspend fun markMistakeResolved(uid: String, mistake: MistakeLogEntity) {
        val updated = mistake.copy(resolved = true, timestampMs = System.currentTimeMillis())
        dao.upsertMistake(updated)
        awardXp(uid, 20)
        remoteSync.syncMistake(
            mistake.compositeId,
            mistake.topic,
            mistake.question,
            mistake.userAnswer,
            mistake.correctionSummary,
            true
        )
    }

    suspend fun saveChatMessage(
        uid: String,
        sessionId: String,
        role: String,
        text: String,
        languageCode: String,
        isMistakeCorrection: Boolean = false
    ) {
        dao.insertChatMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = uid,
                role = role,
                text = text,
                languageCode = languageCode,
                isMistakeCorrection = isMistakeCorrection
            )
        )
    }

    suspend fun clearChatSession(uid: String, sessionId: String) {
        dao.clearChatSession(uid, sessionId)
    }

    suspend fun syncWithCloud(uid: String): Result<String> {
        return try {
            val profile = dao.getProfileOnce(uid)
            if (profile != null) {
                // Pull remote profile if it has higher XP (never overwrite higher local progress)
                val remoteProfileRes = remoteSync.getRemoteProfile(uid)
                val remoteProfile = remoteProfileRes.getOrNull()
                if (remoteProfile != null && remoteProfile.xpPoints > profile.xpPoints) {
                    val merged = profile.copy(
                        xpPoints = remoteProfile.xpPoints.toInt(),
                        streakDays = maxOf(profile.streakDays, remoteProfile.streakDays.toInt()),
                        phoneNumber = remoteProfile.phoneNumber ?: profile.phoneNumber,
                        phoneVerified = profile.phoneVerified || remoteProfile.phoneVerified
                    )
                    dao.upsertProfile(merged)
                    safeCloudProfileSync(merged)
                } else {
                    safeCloudProfileSync(profile)
                }
            }

            // Merge remote progress without losing local progress
            val remoteProgress = remoteSync.fetchAllProgressOnce().getOrNull().orEmpty()
            for (rp in remoteProgress) {
                val cid = "$uid:${rp.itemType}:${rp.itemId}"
                val local = dao.getProgressById(cid)
                if (local == null || rp.quizScorePercent > local.quizScorePercent || (rp.completed && !local.completed)) {
                    dao.upsertProgress(
                        LearningProgressEntity(
                            compositeId = cid,
                            userId = uid,
                            itemId = rp.itemId,
                            itemType = rp.itemType,
                            completed = (local?.completed == true) || rp.completed,
                            quizScorePercent = maxOf(local?.quizScorePercent ?: 0, rp.quizScorePercent.toInt()),
                            lastPositionMs = maxOf(local?.lastPositionMs ?: 0L, rp.lastPositionMs)
                        )
                    )
                }
            }

            // Push all local progress
            val localProgress = dao.observeProgress(uid).first()
            for (lp in localProgress) {
                remoteSync.syncProgressRecord(
                    lp.itemId,
                    lp.itemType,
                    lp.completed,
                    lp.quizScorePercent,
                    lp.lastPositionMs
                )
            }

            preferences.markCloudSynced(System.currentTimeMillis())
            Result.success("Cloud sync completed (${localProgress.size} records)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun awardXp(uid: String, delta: Int) {
        val current = dao.getProfileOnce(uid) ?: return
        val updated = current.copy(
            xpPoints = (current.xpPoints + delta).coerceAtMost(1_000_000),
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        safeCloudProfileSync(updated)
    }

    private suspend fun unlockAchievement(uid: String, achievementId: String, title: String, description: String) {
        dao.insertAchievementIfNew(
            AchievementEntity(
                compositeId = "$uid:$achievementId",
                userId = uid,
                achievementId = achievementId,
                title = title,
                description = description
            )
        )
    }

    private suspend fun checkMilestoneAchievementsAndCertificates(uid: String) {
        val allProgress = dao.observeProgress(uid).first()
        val completedLabs = allProgress.count { it.itemType == "LAB" && it.completed }
        val completedTotal = allProgress.count { it.completed }
        val profile = dao.getProfileOnce(uid)

        if (completedLabs >= 1) {
            unlockAchievement(uid, "first_lab", "Hands-On Defender", "Completed your first practical security simulator")
        }
        if (completedLabs >= 5) {
            unlockAchievement(uid, "lab_specialist", "Cyber Range Specialist", "Completed 5 isolated practical labs")
        }
        if (completedTotal >= 3) {
            val avgScore = allProgress.filter { it.quizScorePercent > 0 }
                .map { it.quizScorePercent }
                .average()
                .let { if (it.isNaN()) 85 else it.toInt() }
            val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
            val certId = "cert_cyber_fundamentals"
            val cert = CertificateEntity(
                compositeId = "$uid:$certId",
                userId = uid,
                certId = certId,
                courseTitle = "Cybersecurity Fundamentals",
                recipientName = profile?.displayName ?: "AURION Learner",
                scorePercent = avgScore,
                issuedLabel = dateLabel
            )
            dao.upsertCertificate(cert)
            remoteSync.syncCertificate(
                certId,
                cert.courseTitle,
                cert.recipientName,
                cert.scorePercent,
                cert.issuedLabel
            )
        }
        if (completedLabs >= 8) {
            val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
            val certId = "cert_defensive_labs"
            val cert = CertificateEntity(
                compositeId = "$uid:$certId",
                userId = uid,
                certId = certId,
                courseTitle = "Practical Defensive Operations",
                recipientName = profile?.displayName ?: "AURION Learner",
                scorePercent = 92,
                issuedLabel = dateLabel
            )
            dao.upsertCertificate(cert)
            remoteSync.syncCertificate(
                certId,
                cert.courseTitle,
                cert.recipientName,
                cert.scorePercent,
                cert.issuedLabel
            )
        }
    }

    private suspend fun safeCloudProfileSync(profile: UserProfileEntity) {
        remoteSync.upsertUserProfile(
            displayName = profile.displayName,
            email = profile.email,
            phoneNumber = profile.phoneNumber.takeIf { it.isNotBlank() },
            phoneVerified = profile.phoneVerified,
            preferredLanguageCode = profile.preferredLanguageCode,
            xpPoints = profile.xpPoints,
            streakDays = profile.streakDays
        )
    }
}
