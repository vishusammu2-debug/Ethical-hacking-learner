package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class SpeechPlaybackState {
    IDLE,
    SPEAKING,
    PAUSED
}

data class VoiceEngineState(
    val ttsReady: Boolean = false,
    val playbackState: SpeechPlaybackState = SpeechPlaybackState.IDLE,
    val isListening: Boolean = false,
    val activeSpeechSupported: Boolean = true,
    val statusNotice: String? = null
)

class AurionVoiceEngine(private val context: Context) {
    private val _state = MutableStateFlow(VoiceEngineState())
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private var queuedSentences: List<String> = emptyList()
    private var currentSentenceIndex: Int = 0
    private var currentLanguageCode: String = "en"
    private var currentSpeechRate: Float = 1.0f

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (_state.value.playbackState == SpeechPlaybackState.SPEAKING) {
                            currentSentenceIndex++
                            if (currentSentenceIndex < queuedSentences.size) {
                                speakCurrentSentence()
                            } else {
                                _state.value = _state.value.copy(playbackState = SpeechPlaybackState.IDLE)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(playbackState = SpeechPlaybackState.IDLE)
                    }
                })
            }
            _state.value = _state.value.copy(ttsReady = ready)
        }
    }

    fun isLanguageSpeechSupported(languageCode: String): Boolean {
        val engine = tts ?: return IndianLanguages.byCode(languageCode).commonlySupportedTts
        val lang = IndianLanguages.byCode(languageCode)
        val locale = IndianLanguages.toLocale(lang)
        val res = engine.isLanguageAvailable(locale)
        return res == TextToSpeech.LANG_AVAILABLE ||
            res == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            res == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    }

    fun speak(text: String, languageCode: String, speechRate: Float) {
        val engine = tts ?: return
        val cleaned = text.replace(Regex("[*#`_]"), "").trim()
        if (cleaned.isEmpty()) return

        currentLanguageCode = languageCode
        currentSpeechRate = speechRate.coerceIn(0.6f, 1.6f)

        val lang = IndianLanguages.byCode(languageCode)
        val targetLocale = IndianLanguages.toLocale(lang)
        val availability = engine.isLanguageAvailable(targetLocale)
        val supported = availability >= TextToSpeech.LANG_AVAILABLE

        val notice = if (!supported) {
            engine.language = Locale.forLanguageTag("en-IN")
            "${lang.englishName} voice pack is unavailable on this device — speaking in English fallback."
        } else {
            engine.language = targetLocale
            null
        }

        engine.setSpeechRate(currentSpeechRate)
        queuedSentences = cleaned.split(Regex("(?<=[.!?।\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(cleaned) }
        currentSentenceIndex = 0

        _state.value = _state.value.copy(
            playbackState = SpeechPlaybackState.SPEAKING,
            activeSpeechSupported = supported,
            statusNotice = notice
        )
        speakCurrentSentence()
    }

    private fun speakCurrentSentence() {
        val engine = tts ?: return
        val sentence = queuedSentences.getOrNull(currentSentenceIndex) ?: run {
            _state.value = _state.value.copy(playbackState = SpeechPlaybackState.IDLE)
            return
        }
        engine.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "aurion_utt_$currentSentenceIndex")
    }

    fun pause() {
        if (_state.value.playbackState == SpeechPlaybackState.SPEAKING) {
            tts?.stop()
            _state.value = _state.value.copy(playbackState = SpeechPlaybackState.PAUSED)
        }
    }

    fun resume() {
        if (_state.value.playbackState == SpeechPlaybackState.PAUSED) {
            tts?.setSpeechRate(currentSpeechRate)
            _state.value = _state.value.copy(playbackState = SpeechPlaybackState.SPEAKING)
            speakCurrentSentence()
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        queuedSentences = emptyList()
        currentSentenceIndex = 0
        _state.value = _state.value.copy(playbackState = SpeechPlaybackState.IDLE)
    }

    fun startVoiceRecognition(
        languageCode: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Voice recognition service is unavailable on this device.")
            return
        }
        stopListening()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        val lang = IndianLanguages.byCode(languageCode)

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, statusNotice = "Listening (${lang.englishName})...")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                _state.value = _state.value.copy(isListening = false, statusNotice = null)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice questions."
                    SpeechRecognizer.ERROR_NETWORK -> "Network unavailable for speech recognition."
                    else -> "Voice input error ($error). You can type your question instead."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _state.value = _state.value.copy(isListening = false, statusNotice = null)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onResult(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false)
    }

    fun release() {
        stopSpeaking()
        stopListening()
        tts?.shutdown()
        tts = null
    }
}
