package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AurionDao {
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    suspend fun getProfileOnce(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM learning_progress WHERE userId = :uid ORDER BY updatedAtMs DESC")
    fun observeProgress(uid: String): Flow<List<LearningProgressEntity>>

    @Query("SELECT * FROM learning_progress WHERE compositeId = :compositeId LIMIT 1")
    suspend fun getProgressById(compositeId: String): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LearningProgressEntity)

    @Query("SELECT * FROM chat_messages WHERE userId = :uid AND sessionId = :sessionId ORDER BY timestampMs ASC")
    fun observeChatSession(uid: String, sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT DISTINCT sessionId FROM chat_messages WHERE userId = :uid ORDER BY timestampMs DESC")
    fun observeChatSessionIds(uid: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE userId = :uid AND sessionId = :sessionId")
    suspend fun clearChatSession(uid: String, sessionId: String)

    @Query("SELECT * FROM mistake_logs WHERE userId = :uid ORDER BY timestampMs DESC")
    fun observeMistakes(uid: String): Flow<List<MistakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(mistake: MistakeLogEntity)

    @Query("SELECT * FROM bookmarks WHERE userId = :uid ORDER BY createdAtMs DESC")
    fun observeBookmarks(uid: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE compositeId = :compositeId")
    suspend fun deleteBookmark(compositeId: String)

    @Query("SELECT * FROM achievements WHERE userId = :uid ORDER BY unlockedAtMs DESC")
    fun observeAchievements(uid: String): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementIfNew(achievement: AchievementEntity)

    @Query("SELECT * FROM certificates WHERE userId = :uid ORDER BY createdAtMs DESC")
    fun observeCertificates(uid: String): Flow<List<CertificateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCertificate(certificate: CertificateEntity)
}
