package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aurionDataStore: DataStore<Preferences> by preferencesDataStore(name = "aurion_settings")

data class AurionSettingsState(
    val selectedLanguageCode: String = "en",
    val autoDetectLanguage: Boolean = true,
    val speechRate: Float = 1.0f,
    val autoSpeakAi: Boolean = false,
    val captionsEnabled: Boolean = true,
    val preferredVideoQuality: String = "Auto (HD)",
    val darkThemeEnabled: Boolean = true,
    val lastCloudSyncMs: Long = 0L,
    val hasSeenOnboardingLanguage: Boolean = false
)

class AurionPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val AUTO_DETECT_LANG = booleanPreferencesKey("auto_detect_lang")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_SPEAK_AI = booleanPreferencesKey("auto_speak_ai")
        val CAPTIONS_ENABLED = booleanPreferencesKey("captions_enabled")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val SEEN_LANG_PICKER = booleanPreferencesKey("seen_lang_picker")
    }

    val settingsFlow: Flow<AurionSettingsState> = context.aurionDataStore.data.map { prefs ->
        AurionSettingsState(
            selectedLanguageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANG] ?: true,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            autoSpeakAi = prefs[Keys.AUTO_SPEAK_AI] ?: false,
            captionsEnabled = prefs[Keys.CAPTIONS_ENABLED] ?: true,
            preferredVideoQuality = prefs[Keys.VIDEO_QUALITY] ?: "Auto (HD)",
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            lastCloudSyncMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            hasSeenOnboardingLanguage = prefs[Keys.SEEN_LANG_PICKER] ?: false
        )
    }

    suspend fun setLanguageCode(code: String) {
        context.aurionDataStore.edit {
            it[Keys.LANGUAGE_CODE] = code
            it[Keys.SEEN_LANG_PICKER] = true
        }
    }

    suspend fun setAutoDetectLanguage(enabled: Boolean) {
        context.aurionDataStore.edit { it[Keys.AUTO_DETECT_LANG] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.aurionDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setAutoSpeakAi(enabled: Boolean) {
        context.aurionDataStore.edit { it[Keys.AUTO_SPEAK_AI] = enabled }
    }

    suspend fun setCaptionsEnabled(enabled: Boolean) {
        context.aurionDataStore.edit { it[Keys.CAPTIONS_ENABLED] = enabled }
    }

    suspend fun setVideoQuality(quality: String) {
        context.aurionDataStore.edit { it[Keys.VIDEO_QUALITY] = quality }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.aurionDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun markCloudSynced(timestampMs: Long) {
        context.aurionDataStore.edit { it[Keys.LAST_SYNC_MS] = timestampMs }
    }
}
