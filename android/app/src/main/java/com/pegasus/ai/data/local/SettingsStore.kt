package com.pegasus.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "pegasus_settings")

data class PegasusSettings(
    val backendUrl: String = "http://10.0.2.2:8000",
    val voiceLanguage: String = "en-US",
    val voiceGender: String = "female",
    val wakeWordEnabled: Boolean = false,
    val continuousConversation: Boolean = true,
    val privateMode: Boolean = false,
    val ttsEnabled: Boolean = true,
    val wakeWordPhrase: String = "hey pegasus",
    val appLockEnabled: Boolean = false,
)

/** Non-secret preferences. API keys live in encrypted storage (SecurityManager). */
class SettingsStore(context: Context) {
    private val dataStore = context.dataStore

    val settings: Flow<PegasusSettings> = dataStore.data.map { prefs ->
        PegasusSettings(
            backendUrl = prefs[KEY_BACKEND_URL] ?: PegasusSettings().backendUrl,
            voiceLanguage = prefs[KEY_VOICE_LANGUAGE] ?: PegasusSettings().voiceLanguage,
            voiceGender = prefs[KEY_VOICE_GENDER] ?: PegasusSettings().voiceGender,
            wakeWordEnabled = prefs[KEY_WAKE_WORD] ?: false,
            continuousConversation = prefs[KEY_CONTINUOUS] ?: true,
            privateMode = prefs[KEY_PRIVATE_MODE] ?: false,
            ttsEnabled = prefs[KEY_TTS_ENABLED] ?: true,
            wakeWordPhrase = prefs[KEY_WAKE_PHRASE] ?: "hey pegasus",
            appLockEnabled = prefs[KEY_APP_LOCK] ?: false,
        )
    }

    suspend fun setBackendUrl(value: String) = dataStore.edit { it[KEY_BACKEND_URL] = value }
    suspend fun setVoiceLanguage(value: String) = dataStore.edit { it[KEY_VOICE_LANGUAGE] = value }
    suspend fun setVoiceGender(value: String) = dataStore.edit { it[KEY_VOICE_GENDER] = value }
    suspend fun setWakeWordEnabled(value: Boolean) = dataStore.edit { it[KEY_WAKE_WORD] = value }
    suspend fun setContinuousConversation(value: Boolean) = dataStore.edit { it[KEY_CONTINUOUS] = value }
    suspend fun setPrivateMode(value: Boolean) = dataStore.edit { it[KEY_PRIVATE_MODE] = value }
    suspend fun setTtsEnabled(value: Boolean) = dataStore.edit { it[KEY_TTS_ENABLED] = value }
    suspend fun setWakeWordPhrase(value: String) = dataStore.edit { it[KEY_WAKE_PHRASE] = value }
    suspend fun setAppLockEnabled(value: Boolean) = dataStore.edit { it[KEY_APP_LOCK] = value }

    private companion object {
        val KEY_BACKEND_URL = stringPreferencesKey("backend_url")
        val KEY_VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val KEY_VOICE_GENDER = stringPreferencesKey("voice_gender")
        val KEY_WAKE_WORD = booleanPreferencesKey("wake_word")
        val KEY_CONTINUOUS = booleanPreferencesKey("continuous_conversation")
        val KEY_PRIVATE_MODE = booleanPreferencesKey("private_mode")
        val KEY_TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val KEY_WAKE_PHRASE = stringPreferencesKey("wake_word_phrase")
        val KEY_APP_LOCK = booleanPreferencesKey("app_lock")
    }
}
