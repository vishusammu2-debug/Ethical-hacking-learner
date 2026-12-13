package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AurionAiBrain"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MIN_REQUEST_INTERVAL_MS = 1_100L
private const val MAX_REQUESTS_PER_MINUTE = 18

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AiConnectionStatus(val label: String) {
    READY("AI Brain Connected"),
    THINKING("AI Analyzing..."),
    OFFLINE("Offline Mode — AI Paused"),
    RATE_LIMITED("Rate Limit Cooldown"),
    PROVIDER_ERROR("AI Service Unavailable")
}

data class MistakeEvaluation(
    val isCorrect: Boolean,
    val isPartiallyCorrect: Boolean,
    val identifiedMistake: String,
    val whyWrong: String,
    val correctAnswer: String,
    val correctReasoning: String,
    val example: String,
    val howToAvoid: String,
    val alternativeValidNote: String = ""
)

data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class VideoStudyPack(
    val summary: String,
    val keyPoints: List<String>,
    val realWorldExample: String,
    val quiz: List<GeneratedQuizQuestion>
)

/**
 * ONE centralized AI service powering AI Chat, 4D Tutors, Video Theory,
 * Automatic Student Mistake Correction, Translation, and Practical Lab Assistance.
 */
class AurionAiBrain(private val context: Context) {

    private val _status = MutableStateFlow(
        if (isNetworkOnline()) AiConnectionStatus.READY else AiConnectionStatus.OFFLINE
    )
    val status: StateFlow<AiConnectionStatus> = _status.asStateFlow()

    private val rateMutex = Mutex()
    private val requestTimestamps = ArrayDeque<Long>()

    private val systemPrompt = content {
        text(
            "You are AURION, India's premier AI Cybersecurity Mentor (Made in India). " +
                "Tagline: LEARN. DEFEND. PROTECT. " +
                "Teach defensive cybersecurity, networking, Linux, cryptography, web security, " +
                "digital forensics, secure coding, and incident response clearly, accurately, and safely. " +
                "NEVER provide instructions for attacking real targets, unauthorized access, or malware creation. " +
                "Match the student's selected or detected language (English or any of the 22 Indian languages, or mixed Hinglish). " +
                "Keep explanations structured, friendly, and practical."
        )
    }

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryChatModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val mistakeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "isCorrect" to Schema.boolean("True if student's answer is fully valid"),
                "isPartiallyCorrect" to Schema.boolean("True if student got part of the concept right"),
                "identifiedMistake" to Schema.string("Specific mistake or gap identified"),
                "whyWrong" to Schema.string("Clear explanation of why the answer is wrong or incomplete"),
                "correctAnswer" to Schema.string("The accurate defensive cybersecurity answer"),
                "correctReasoning" to Schema.string("Step-by-step reasoning behind the correct answer"),
                "example" to Schema.string("Concrete defensive real-world example"),
                "howToAvoid" to Schema.string("Practical rule of thumb to avoid this mistake"),
                "alternativeValidNote" to Schema.string("Note recognizing valid alternative phrasings")
            ),
            optionalProperties = listOf("alternativeValidNote")
        )
    }

    private fun mistakeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mistakeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryMistakeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = mistakeConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackMistakeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = mistakeConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val studyPackSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Concise summary of the video lesson"),
                "keyPoints" to Schema.array(Schema.string(), "4 to 6 key takeaways"),
                "realWorldExample" to Schema.string("Practical defensive example"),
                "quiz" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string(), "4 concise options"),
                            "correctIndex" to Schema.integer("0-based index of the correct option"),
                            "explanation" to Schema.string("Why the correct option works")
                        )
                    ),
                    "3 multiple-choice revision questions"
                )
            )
        )
    }

    private fun studyPackConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studyPackSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryStudyPackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = studyPackConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackStudyPackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = studyPackConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun refreshConnectivityStatus() {
        val online = isNetworkOnline()
        if (!online) {
            _status.value = AiConnectionStatus.OFFLINE
        } else if (_status.value == AiConnectionStatus.OFFLINE) {
            _status.value = AiConnectionStatus.READY
        }
    }

    private suspend fun enforceRateLimit() {
        rateMutex.withLock {
            val now = System.currentTimeMillis()
            while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() > 60_000L) {
                requestTimestamps.removeFirst()
            }
            val last = requestTimestamps.lastOrNull()
            if (last != null && now - last < MIN_REQUEST_INTERVAL_MS) {
                _status.value = AiConnectionStatus.RATE_LIMITED
                throw IllegalStateException("Please wait a moment before sending another AI request.")
            }
            if (requestTimestamps.size >= MAX_REQUESTS_PER_MINUTE) {
                _status.value = AiConnectionStatus.RATE_LIMITED
                throw IllegalStateException("Rate limit reached (18 requests/min). Please pause briefly.")
            }
            requestTimestamps.addLast(now)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (!isNetworkOnline()) {
            _status.value = AiConnectionStatus.OFFLINE
            throw IllegalStateException("You are offline. Connect to the internet to reach AURION AI Brain.")
        }
        enforceRateLimit()
        _status.value = AiConnectionStatus.THINKING

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                _status.value = AiConnectionStatus.PROVIDER_ERROR
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }.also {
            _status.value = if (isNetworkOnline()) AiConnectionStatus.READY else AiConnectionStatus.OFFLINE
        }
    }

    fun streamChatReply(
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        targetLanguageCode: String,
        modeHint: String = ""
    ): Flow<String> = flow {
        val lang = IndianLanguages.byCode(targetLanguageCode)
        val promptBuilder = buildString {
            append("Respond in ${lang.englishName} (${lang.nativeName})")
            if (lang.code == "hi") {
                append(" or natural Hinglish if the student wrote in Hinglish")
            }
            append(".\n")
            if (modeHint.isNotBlank()) {
                append("Context: $modeHint\n")
            }
            append("Student question: $userMessage")
        }

        val historyContent: List<Content> = historyPairs.takeLast(10).map { (role, text) ->
            content(role = if (role == "user") "user" else "model") { text(text) }
        }

        val fullReply = runWithFallback { model ->
            val chat = model.startChat(history = historyContent)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptBuilder.trim()).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please retry.")
        }
    }

    suspend fun evaluateStudentAnswer(
        topic: String,
        question: String,
        expectedConcept: String,
        studentAnswer: String,
        targetLanguageCode: String
    ): Result<MistakeEvaluation> {
        return try {
            val lang = IndianLanguages.byCode(targetLanguageCode)
            val prompt = """
                Evaluate this cybersecurity student's answer fairly, recognizing partially correct answers and valid alternatives.
                Respond in ${lang.englishName} (${lang.nativeName}).
                Topic: $topic
                Question: $question
                Expected core concept: $expectedConcept
                Student's answer: $studentAnswer
            """.trimIndent()

            val jsonText = runWithFallback(primaryMistakeModel, fallbackMistakeModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Empty evaluation from AI."))
            }
            val parsed = parseMistakeEvaluationJson(jsonText)
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "evaluateStudentAnswer failed", e)
            _status.value = if (!isNetworkOnline()) AiConnectionStatus.OFFLINE else AiConnectionStatus.PROVIDER_ERROR
            Result.failure(e)
        }
    }

    suspend fun generateVideoStudyPack(
        videoTitle: String,
        transcript: String,
        targetLanguageCode: String
    ): Result<VideoStudyPack> {
        return try {
            val lang = IndianLanguages.byCode(targetLanguageCode)
            val prompt = """
                Create a study summary, key takeaways, a practical defensive example, and a 3-question quiz for this video lesson.
                Write all fields in ${lang.englishName} (${lang.nativeName}).
                Video Title: $videoTitle
                Transcript / Context:
                $transcript
            """.trimIndent()

            val jsonText = runWithFallback(primaryStudyPackModel, fallbackStudyPackModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Empty study pack from AI."))
            }
            Result.success(parseStudyPackJson(jsonText))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateVideoStudyPack failed", e)
            _status.value = if (!isNetworkOnline()) AiConnectionStatus.OFFLINE else AiConnectionStatus.PROVIDER_ERROR
            Result.failure(e)
        }
    }

    suspend fun translateText(text: String, targetLanguageCode: String): Result<String> {
        return try {
            val lang = IndianLanguages.byCode(targetLanguageCode)
            val prompt = "Translate the following cybersecurity educational text accurately into ${lang.englishName} (${lang.nativeName}). Preserve technical terms clearly:\n\n$text"
            val result = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (result.isBlank()) Result.failure(IllegalStateException("Translation returned empty text."))
            else Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    companion object {
        fun parseMistakeEvaluationJson(jsonText: String): MistakeEvaluation {
            val obj = JSONObject(jsonText)
            return MistakeEvaluation(
                isCorrect = obj.optBoolean("isCorrect", false),
                isPartiallyCorrect = obj.optBoolean("isPartiallyCorrect", false),
                identifiedMistake = obj.optString("identifiedMistake", "Concept gap detected."),
                whyWrong = obj.optString("whyWrong", "Review the underlying defensive mechanism."),
                correctAnswer = obj.optString("correctAnswer", ""),
                correctReasoning = obj.optString("correctReasoning", ""),
                example = obj.optString("example", ""),
                howToAvoid = obj.optString("howToAvoid", ""),
                alternativeValidNote = obj.optString("alternativeValidNote", "")
            )
        }

        fun parseStudyPackJson(jsonText: String): VideoStudyPack {
            val obj = JSONObject(jsonText)
            val summary = obj.optString("summary", "")
            val kpArr = obj.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (kpArr != null) {
                    for (i in 0 until kpArr.length()) {
                        add(kpArr.optString(i))
                    }
                }
            }
            val example = obj.optString("realWorldExample", "")
            val qArr = obj.optJSONArray("quiz")
            val quiz = buildList {
                if (qArr != null) {
                    for (i in 0 until qArr.length()) {
                        val qObj = qArr.getJSONObject(i)
                        val optsArr = qObj.optJSONArray("options")
                        val opts = buildList {
                            if (optsArr != null) {
                                for (j in 0 until optsArr.length()) add(optsArr.optString(j))
                            }
                        }
                        add(
                            GeneratedQuizQuestion(
                                question = qObj.optString("question"),
                                options = opts,
                                correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, maxOf(0, opts.size - 1)),
                                explanation = qObj.optString("explanation")
                            )
                        )
                    }
                }
            }
            return VideoStudyPack(summary, keyPoints, example, quiz)
        }
    }
}
