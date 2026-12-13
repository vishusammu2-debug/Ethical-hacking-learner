package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiConnectionStatus
import com.example.ai.AurionAiBrain
import com.example.ai.AurionVoiceEngine
import com.example.ai.IndianLanguages
import com.example.ai.MistakeEvaluation
import com.example.ai.VideoStudyPack
import com.example.ai.VoiceEngineState
import com.example.data.curriculum.AurionCurriculum
import com.example.data.local.AchievementEntity
import com.example.data.local.AurionSettingsState
import com.example.data.local.BookmarkEntity
import com.example.data.local.CertificateEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LearningProgressEntity
import com.example.data.local.MistakeLogEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.AurionRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AurionViewModel"

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class Streaming(val text: String) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

sealed interface MistakeCheckUiState {
    data object Idle : MistakeCheckUiState
    data object Evaluating : MistakeCheckUiState
    data class Evaluated(val evaluation: MistakeEvaluation) : MistakeCheckUiState
    data class Error(val message: String) : MistakeCheckUiState
}

class AurionViewModel(
    private val repository: AurionRepository,
    val aiBrain: AurionAiBrain,
    val voiceEngine: AurionVoiceEngine,
    val currentUserId: String
) : ViewModel() {

    constructor(appContext: Context, currentUserId: String) : this(
        repository = AurionRepository(appContext),
        aiBrain = AurionAiBrain(appContext),
        voiceEngine = AurionVoiceEngine(appContext),
        currentUserId = currentUserId
    )

    val settings: StateFlow<AurionSettingsState> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AurionSettingsState())

    val profile: StateFlow<UserProfileEntity?> = repository.observeProfile(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val progressList: StateFlow<List<LearningProgressEntity>> = repository.observeProgress(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.observeBookmarks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mistakes: StateFlow<List<MistakeLogEntity>> = repository.observeMistakes(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = repository.observeAchievements(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val certificates: StateFlow<List<CertificateEntity>> = repository.observeCertificates(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val aiStatus: StateFlow<AiConnectionStatus> = aiBrain.status
    val voiceState: StateFlow<VoiceEngineState> = voiceEngine.state

    private val _activeChatSessionId = MutableStateFlow("default_session")
    val activeChatSessionId: StateFlow<String> = _activeChatSessionId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val chatMessages: StateFlow<List<ChatMessageEntity>> = _activeChatSessionId
        .flatMapLatest { sid -> repository.observeChatSession(currentUserId, sid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatSessionIds: StateFlow<List<String>> = repository.observeChatSessionIds(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _chatAiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val chatAiState: StateFlow<AiGenerationState> = _chatAiState.asStateFlow()

    private val _tutorAiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val tutorAiState: StateFlow<AiGenerationState> = _tutorAiState.asStateFlow()

    private val _mistakeCheckState = MutableStateFlow<MistakeCheckUiState>(MistakeCheckUiState.Idle)
    val mistakeCheckState: StateFlow<MistakeCheckUiState> = _mistakeCheckState.asStateFlow()

    private val _videoStudyPack = MutableStateFlow<VideoStudyPack?>(null)
    val videoStudyPack: StateFlow<VideoStudyPack?> = _videoStudyPack.asStateFlow()

    private val _videoAiBusy = MutableStateFlow(false)
    val videoAiBusy: StateFlow<Boolean> = _videoAiBusy.asStateFlow()

    private val _videoAiAnswer = MutableStateFlow<String?>(null)
    val videoAiAnswer: StateFlow<String?> = _videoAiAnswer.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var activeChatJob: Job? = null
    private var activeTutorJob: Job? = null

    init {
        val firebaseUser = Firebase.auth.currentUser
        viewModelScope.launch {
            repository.ensureUserInitialized(
                uid = currentUserId,
                displayName = firebaseUser?.displayName ?: "AURION Learner",
                email = firebaseUser?.email ?: "",
                phoneNumber = firebaseUser?.phoneNumber,
                phoneVerified = !firebaseUser?.phoneNumber.isNullOrBlank()
            )
            aiBrain.refreshConnectivityStatus()
        }
    }

    fun sendChatMessage(rawText: String, modeHint: String = "") {
        val question = rawText.trim()
        if (question.isEmpty()) return

        activeChatJob?.cancel()
        val sessionId = _activeChatSessionId.value
        val currentSettings = settings.value
        val langCode = if (currentSettings.autoDetectLanguage) {
            IndianLanguages.detectLanguageCode(question, currentSettings.selectedLanguageCode)
        } else {
            currentSettings.selectedLanguageCode
        }

        activeChatJob = viewModelScope.launch {
            repository.saveChatMessage(currentUserId, sessionId, "user", question, langCode)
            val history = chatMessages.value.map { it.role to it.text }
            _chatAiState.value = AiGenerationState.Loading

            try {
                var finalAnswer = ""
                aiBrain.streamChatReply(history, question, langCode, modeHint)
                    .catch { e -> throw e }
                    .collect { partial ->
                        finalAnswer = partial
                        _chatAiState.value = AiGenerationState.Streaming(partial)
                    }
                if (finalAnswer.isNotBlank()) {
                    repository.saveChatMessage(currentUserId, sessionId, "model", finalAnswer, langCode)
                    _chatAiState.value = AiGenerationState.Idle
                    if (currentSettings.autoSpeakAi) {
                        voiceEngine.speak(finalAnswer, langCode, currentSettings.speechRate)
                    }
                } else {
                    _chatAiState.value = AiGenerationState.Error("Empty response from AI.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatAiState.value = AiGenerationState.Error(
                    e.localizedMessage ?: "AI Mentor is temporarily unavailable."
                )
            }
        }
    }

    fun retryLastChatMessage() {
        val lastUserMsg = chatMessages.value.lastOrNull { it.role == "user" } ?: return
        sendChatMessage(lastUserMsg.text)
    }

    fun startNewChatSession() {
        _activeChatSessionId.value = "session_${System.currentTimeMillis()}"
        _chatAiState.value = AiGenerationState.Idle
    }

    fun selectChatSession(sessionId: String) {
        _activeChatSessionId.value = sessionId
        _chatAiState.value = AiGenerationState.Idle
    }

    fun clearCurrentChat() {
        viewModelScope.launch {
            repository.clearChatSession(currentUserId, _activeChatSessionId.value)
            _chatAiState.value = AiGenerationState.Idle
        }
    }

    fun askTutor(subjectTitle: String, stepTitle: String, prompt: String, speakOutLoud: Boolean = true) {
        activeTutorJob?.cancel()
        val currentSettings = settings.value
        val langCode = if (currentSettings.autoDetectLanguage) {
            IndianLanguages.detectLanguageCode(prompt, currentSettings.selectedLanguageCode)
        } else {
            currentSettings.selectedLanguageCode
        }

        activeTutorJob = viewModelScope.launch {
            _tutorAiState.value = AiGenerationState.Loading
            try {
                var finalText = ""
                aiBrain.streamChatReply(
                    historyPairs = emptyList(),
                    userMessage = prompt,
                    targetLanguageCode = langCode,
                    modeHint = "4D AI Tutor for $subjectTitle — Current Lesson Step: $stepTitle. Teach step-by-step clearly."
                ).collect { partial ->
                    finalText = partial
                    _tutorAiState.value = AiGenerationState.Streaming(partial)
                }
                if (finalText.isNotBlank()) {
                    _tutorAiState.value = AiGenerationState.Streaming(finalText)
                    if (speakOutLoud) {
                        voiceEngine.speak(finalText, langCode, currentSettings.speechRate)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor AI error", e)
                _tutorAiState.value = AiGenerationState.Error(e.localizedMessage ?: "Tutor AI failed.")
            }
        }
    }

    fun evaluateStudentMistake(
        topic: String,
        question: String,
        expectedConcept: String,
        studentAnswer: String,
        itemIdForProgress: String? = null,
        itemTypeForProgress: String = "LESSON",
        speakFeedback: Boolean = true
    ) {
        val answer = studentAnswer.trim()
        if (answer.isEmpty()) {
            _mistakeCheckState.value = MistakeCheckUiState.Error("Please enter an answer to evaluate.")
            return
        }
        val currentSettings = settings.value
        val langCode = if (currentSettings.autoDetectLanguage) {
            IndianLanguages.detectLanguageCode(answer, currentSettings.selectedLanguageCode)
        } else {
            currentSettings.selectedLanguageCode
        }

        viewModelScope.launch {
            _mistakeCheckState.value = MistakeCheckUiState.Evaluating
            val res = aiBrain.evaluateStudentAnswer(topic, question, expectedConcept, answer, langCode)
            res.onSuccess { eval ->
                _mistakeCheckState.value = MistakeCheckUiState.Evaluated(eval)
                if (!eval.isCorrect) {
                    val summary = "${eval.identifiedMistake} Correct approach: ${eval.correctAnswer}"
                    repository.logMistake(currentUserId, topic, question, answer, summary, resolved = false)
                } else if (itemIdForProgress != null) {
                    repository.recordLessonOrQuizCompletion(currentUserId, itemIdForProgress, itemTypeForProgress, 100, true)
                }

                if (speakFeedback) {
                    val spokenText = if (eval.isCorrect) {
                        "Correct! ${eval.correctReasoning}"
                    } else {
                        "Here is the correction. ${eval.identifiedMistake}. ${eval.whyWrong}. The correct answer is: ${eval.correctAnswer}. ${eval.howToAvoid}"
                    }
                    voiceEngine.speak(spokenText, langCode, currentSettings.speechRate)
                }
            }.onFailure { err ->
                // Offline deterministic fallback check if AI is unreachable
                if (!aiBrain.isNetworkOnline()) {
                    val keywords = expectedConcept.lowercase().split(Regex("\\W+")).filter { it.length > 4 }.distinct()
                    val matched = keywords.count { answer.lowercase().contains(it) }
                    val ratio = if (keywords.isNotEmpty()) matched.toFloat() / keywords.size else 0f
                    val offlineEval = MistakeEvaluation(
                        isCorrect = ratio >= 0.45f,
                        isPartiallyCorrect = ratio in 0.2f..0.44f,
                        identifiedMistake = if (ratio >= 0.45f) "No major mistake detected (offline check)." else "Key concept missing while offline.",
                        whyWrong = if (ratio >= 0.45f) "Your answer aligns with the core defensive concept." else "Your response missed core defense concepts.",
                        correctAnswer = expectedConcept,
                        correctReasoning = "Connect online for full Gemini 7-step personalized mistake analysis.",
                        example = "Review the lesson notes above and retry.",
                        howToAvoid = "Focus on least privilege, validation, and cryptographic verification.",
                        alternativeValidNote = "Evaluated locally in offline mode."
                    )
                    _mistakeCheckState.value = MistakeCheckUiState.Evaluated(offlineEval)
                } else {
                    _mistakeCheckState.value = MistakeCheckUiState.Error(err.localizedMessage ?: "Evaluation failed.")
                }
            }
        }
    }

    fun resetMistakeCheck() {
        _mistakeCheckState.value = MistakeCheckUiState.Idle
    }

    fun generateStudyPackForVideo(videoId: String) {
        val lesson = AurionCurriculum.videoLessons.firstOrNull { it.id == videoId } ?: return
        val langCode = settings.value.selectedLanguageCode
        viewModelScope.launch {
            _videoAiBusy.value = true
            _videoAiAnswer.value = null
            val result = aiBrain.generateVideoStudyPack(lesson.title, lesson.transcript, langCode)
            _videoAiBusy.value = false
            result.onSuccess { pack ->
                _videoStudyPack.value = pack
            }.onFailure { err ->
                _videoAiAnswer.value = "AI Study Pack unavailable: ${err.localizedMessage}"
            }
        }
    }

    fun askAiAboutVideo(videoTitle: String, transcript: String, question: String) {
        if (question.isBlank()) return
        val langCode = if (settings.value.autoDetectLanguage) {
            IndianLanguages.detectLanguageCode(question, settings.value.selectedLanguageCode)
        } else {
            settings.value.selectedLanguageCode
        }
        viewModelScope.launch {
            _videoAiBusy.value = true
            _videoAiAnswer.value = ""
            try {
                aiBrain.streamChatReply(
                    historyPairs = emptyList(),
                    userMessage = question,
                    targetLanguageCode = langCode,
                    modeHint = "Video Theory Lesson '$videoTitle'. Transcript context: $transcript"
                ).collect { partial ->
                    _videoAiAnswer.value = partial
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _videoAiAnswer.value = "Error: ${e.localizedMessage ?: "Unable to reach AI Tutor."}"
            } finally {
                _videoAiBusy.value = false
            }
        }
    }

    fun clearVideoAiState() {
        _videoStudyPack.value = null
        _videoAiAnswer.value = null
    }

    fun saveVideoPosition(videoId: String, positionMs: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.recordVideoPosition(currentUserId, videoId, positionMs, completed)
        }
    }

    fun completeLessonOrLab(itemId: String, itemType: String, scorePercent: Int) {
        viewModelScope.launch {
            repository.recordLessonOrQuizCompletion(currentUserId, itemId, itemType, scorePercent, true)
        }
    }

    fun toggleBookmark(itemId: String, itemType: String, title: String, subtitle: String) {
        viewModelScope.launch {
            repository.toggleBookmark(currentUserId, itemId, itemType, title, subtitle)
        }
    }

    fun resolveMistake(mistake: MistakeLogEntity) {
        viewModelScope.launch {
            repository.markMistakeResolved(currentUserId, mistake)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            repository.preferences.setLanguageCode(code)
            val current = profile.value
            if (current != null) {
                repository.ensureUserInitialized(
                    uid = currentUserId,
                    displayName = current.displayName,
                    email = current.email,
                    phoneNumber = current.phoneNumber,
                    phoneVerified = current.phoneVerified
                )
            }
        }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setAutoDetectLanguage(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { repository.preferences.setSpeechRate(rate) }
    }

    fun setAutoSpeakAi(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setAutoSpeakAi(enabled) }
    }

    fun setCaptionsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setCaptionsEnabled(enabled) }
    }

    fun setVideoQuality(quality: String) {
        viewModelScope.launch { repository.preferences.setVideoQuality(quality) }
    }

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setDarkThemeEnabled(enabled) }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch { repository.updateDisplayName(currentUserId, name) }
    }

    fun markPhoneVerified(phoneE164: String) {
        viewModelScope.launch { repository.updateVerifiedIndianPhone(currentUserId, phoneE164, true) }
    }

    fun triggerCloudSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = null
            val res = repository.syncWithCloud(currentUserId)
            _isSyncing.value = false
            _syncMessage.value = res.getOrElse { "Cloud sync failed: ${it.localizedMessage}" }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun speakText(text: String) {
        val s = settings.value
        val detected = if (s.autoDetectLanguage) IndianLanguages.detectLanguageCode(text, s.selectedLanguageCode) else s.selectedLanguageCode
        voiceEngine.speak(text, detected, s.speechRate)
    }

    fun translateTextInApp(text: String, targetLangCode: String, onTranslated: (String) -> Unit) {
        viewModelScope.launch {
            val res = aiBrain.translateText(text, targetLangCode)
            res.onSuccess { onTranslated(it) }
                .onFailure { onTranslated("Translation failed: ${it.localizedMessage}") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
