package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before cloud sync.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "item_default" }
    }

    fun observeProgress(): Flow<List<FirestoreProgressRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreProgressRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getRemoteProfile(userId: String): Result<FirestoreUserProfile?> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user read." }
            val snapshot = db.collection("users").document(uid).get().await()
            val profile = if (snapshot.exists()) {
                snapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        phoneNumber: String?,
        phoneVerified: Boolean,
        preferredLanguageCode: String,
        xpPoints: Int,
        streakDays: Int
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val safeName = displayName.trim().ifBlank { "AURION Learner" }.take(80)
            val safeEmail = email.trim().ifBlank { "learner@aurion.in" }.take(120)
            val safeLang = preferredLanguageCode.trim().ifBlank { "en" }.take(10)
            val safeXp = xpPoints.coerceIn(0, 1_000_000)
            val safeStreak = streakDays.coerceIn(0, 36_500)
            val safePhone = phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.take(20)

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phoneNumber" to safePhone,
                    "phoneVerified" to phoneVerified,
                    "preferredLanguageCode" to safeLang,
                    "xpPoints" to safeXp,
                    "streakDays" to safeStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phoneNumber" to safePhone,
                    "phoneVerified" to phoneVerified,
                    "preferredLanguageCode" to safeLang,
                    "xpPoints" to safeXp,
                    "streakDays" to safeStreak,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncProgressRecord(
        itemId: String,
        itemType: String,
        completed: Boolean,
        quizScorePercent: Int,
        lastPositionMs: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/progress"
        return try {
            val uid = requireUserId()
            val safeType = if (itemType in listOf("LESSON", "VIDEO", "LAB")) itemType else "LESSON"
            val docId = sanitizeDocId("${safeType}_${itemId}")
            val docRef = db.collection("users").document(uid).collection("progress").document(docId)
            path = docRef.path

            val safeScore = quizScorePercent.coerceIn(0, 100)
            val safePos = lastPositionMs.coerceIn(0L, 86_400_000L)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "quizScorePercent" to safeScore,
                        "lastPositionMs" to safePos,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "itemId" to itemId.take(100),
                        "itemType" to safeType,
                        "completed" to completed,
                        "quizScorePercent" to safeScore,
                        "lastPositionMs" to safePos,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncBookmark(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String?
    ): Result<Unit> {
        var path = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val safeType = if (itemType in listOf("LESSON", "VIDEO", "LAB", "TUTOR")) itemType else "LESSON"
            val docId = sanitizeDocId("${safeType}_${itemId}")
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            val safeTitle = title.trim().ifBlank { "Saved Topic" }.take(140)
            val safeSubtitle = subtitle?.trim()?.takeIf { it.isNotBlank() }?.take(240)
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "title" to safeTitle,
                    "subtitle" to safeSubtitle,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "itemId" to itemId.take(100),
                    "itemType" to safeType,
                    "title" to safeTitle,
                    "subtitle" to safeSubtitle,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(itemId: String, itemType: String): Result<Unit> {
        var path = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId("${itemType}_${itemId}")
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMistake(
        mistakeId: String,
        topic: String,
        question: String,
        userAnswer: String,
        correctionSummary: String,
        resolved: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated/mistakes"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(mistakeId)
            val docRef = db.collection("users").document(uid).collection("mistakes").document(docId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "resolved" to resolved,
                        "correctionSummary" to correctionSummary.take(1000).ifBlank { "Reviewed" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "topic" to topic.take(120).ifBlank { "Cybersecurity" },
                        "question" to question.take(500).ifBlank { "Question" },
                        "userAnswer" to userAnswer.take(500),
                        "correctionSummary" to correctionSummary.take(1000).ifBlank { "Reviewed" },
                        "resolved" to resolved,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCertificate(
        certId: String,
        courseTitle: String,
        recipientName: String,
        scorePercent: Int,
        issuedLabel: String
    ): Result<Unit> {
        var path = "users/unauthenticated/certificates"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(certId)
            val docRef = db.collection("users").document(uid).collection("certificates").document(docId)
            path = docRef.path
            val existing = docRef.get().await()
            val safeName = recipientName.trim().ifBlank { "AURION Learner" }.take(80)
            val safeScore = scorePercent.coerceIn(0, 100)
            val safeIssued = issuedLabel.trim().ifBlank { "Dec 2026" }.take(40)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "recipientName" to safeName,
                        "scorePercent" to safeScore,
                        "issuedLabel" to safeIssued,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseTitle" to courseTitle.trim().ifBlank { "Cybersecurity Fundamentals" }.take(120),
                        "recipientName" to safeName,
                        "scorePercent" to safeScore,
                        "issuedLabel" to safeIssued,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllProgressOnce(): Result<List<FirestoreProgressRecord>> {
        var path = "users/unauthenticated/progress"
        return try {
            val uid = requireUserId()
            path = "users/$uid/progress"
            val snapshot = db.collection("users").document(uid).collection("progress").get().await()
            val items = snapshot.toObjects(
                FirestoreProgressRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
