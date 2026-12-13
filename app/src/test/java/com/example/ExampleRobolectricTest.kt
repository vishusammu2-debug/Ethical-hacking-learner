package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AurionAiBrain
import com.example.ai.IndianLanguages
import com.example.data.local.AchievementEntity
import com.example.data.local.AurionDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.LearningProgressEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AurionDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AurionDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appBranding_matchesAurionIdentity() {
        assertEquals("AURION", context.getString(R.string.app_name))
        assertEquals("MADE IN INDIA 🇮🇳", context.getString(R.string.brand_made_in_india))
        assertEquals("LEARN. DEFEND. PROTECT.", context.getString(R.string.brand_tagline))
    }

    @Test
    fun roomDao_persistsProgressBookmarksAndDeduplicatesAchievements() = runBlocking {
        val dao = db.aurionDao()
        val uid = "test_user_1"

        dao.upsertProgress(
            LearningProgressEntity(
                compositeId = "${uid}_VIDEO_vid_net",
                userId = uid,
                itemId = "vid_net",
                itemType = "VIDEO",
                completed = true,
                quizScorePercent = 92,
                lastPositionMs = 42_000L,
                updatedAtMs = 1_700_000_000L
            )
        )
        dao.upsertBookmark(
            BookmarkEntity(
                compositeId = "${uid}_LAB_lab_linux",
                userId = uid,
                itemId = "lab_linux",
                itemType = "LAB",
                title = "Linux Sandbox",
                subtitle = "Terminal defense basics",
                createdAtMs = 1_700_000_000L
            )
        )

        val achievement = AchievementEntity(
            compositeId = "${uid}_first_step",
            userId = uid,
            achievementId = "first_step",
            title = "First Shield",
            description = "Completed first cybersecurity module",
            unlockedAtMs = 1_700_000_000L
        )
        dao.insertAchievementIfNew(achievement)
        dao.insertAchievementIfNew(achievement)

        val progressList = dao.observeProgress(uid).first()
        val bookmarks = dao.observeBookmarks(uid).first()
        val achievements = dao.observeAchievements(uid).first()

        assertEquals(1, progressList.size)
        assertEquals(92, progressList.first().quizScorePercent)
        assertEquals(1, bookmarks.size)
        assertEquals(1, achievements.size)
    }

    @Test
    fun jsonParsers_parseMistakeEvaluationAndStudyPack() {
        val mistakeJson = """
            {
              "isCorrect": false,
              "isPartiallyCorrect": true,
              "identifiedMistake": "Confused HTTP port 80 with HTTPS port 443",
              "whyWrong": "Port 80 carries unencrypted plaintext HTTP.",
              "correctAnswer": "443",
              "correctReasoning": "HTTPS uses TLS on TCP port 443.",
              "example": "https://aurion-lab.internal:443",
              "howToAvoid": "Remember S in HTTPS adds TLS and moves from 80 to 443.",
              "alternativeValidNote": "You correctly identified TCP transport."
            }
        """.trimIndent()
        val eval = AurionAiBrain.parseMistakeEvaluationJson(mistakeJson)
        assertTrue(eval.isPartiallyCorrect)
        assertEquals("443", eval.correctAnswer)

        val studyJson = """
            {
              "summary": "DNS translates domain names to IP addresses.",
              "keyPoints": ["Use DNSSEC to prevent spoofing", "SPF/DMARC live in TXT records"],
              "realWorldExample": "Resolving internal service hostnames via private resolver.",
              "quiz": [
                {
                  "question": "Which record maps a domain to an IPv4 address?",
                  "options": ["MX", "A", "TXT", "NS"],
                  "correctIndex": 1,
                  "explanation": "A records store IPv4 mappings."
                }
              ]
            }
        """.trimIndent()
        val pack = AurionAiBrain.parseStudyPackJson(studyJson)
        assertEquals(2, pack.keyPoints.size)
        assertEquals(1, pack.quiz.size)
        assertEquals(1, pack.quiz.first().correctIndex)
    }

    @Test
    fun indianLanguages_contains23LanguagesAndDetectsScripts() {
        assertEquals(23, IndianLanguages.all.size)
        assertEquals("hi", IndianLanguages.detectLanguageCode("फ़ायरवॉल क्या है?"))
        assertEquals("ta", IndianLanguages.detectLanguageCode("ஃபயர்வால் என்றால் என்ன?"))
        assertEquals("bn", IndianLanguages.detectLanguageCode("ফায়ারওয়াল কী?"))
        assertEquals("hi", IndianLanguages.detectLanguageCode("Firewall kya hai bhai samjhao"))
        assertEquals("en", IndianLanguages.detectLanguageCode("Explain TLS handshake", "en"))
    }
}
