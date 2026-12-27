package com.pegasus.ai.ui.vm

import android.content.Context
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.local.PegasusSettings
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(container: AppContainer) : ViewModel() {
    private val store = container.settingsStore
    private val security = container.security

    val settings: StateFlow<PegasusSettings> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PegasusSettings())

    private val _connectionStatus = MutableStateFlow("Not tested")
    val connectionStatus: StateFlow<String> = _connectionStatus

    val biometricAvailable: Boolean = security.biometricAvailable()
    val hasApiKey: Boolean = security.apiKey != null

    fun setBackendUrl(url: String) = viewModelScope.launch { store.setBackendUrl(url.trim()) }
    fun setVoiceLanguage(language: String) = viewModelScope.launch {
        store.setVoiceLanguage(language)
        container.refreshVoiceEngine()
    }
    fun setVoiceGender(gender: String) = viewModelScope.launch {
        store.setVoiceGender(gender)
        container.refreshVoiceEngine()
    }
    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch { store.setWakeWordEnabled(enabled) }
    fun setWakeWordPhrase(phrase: String) = viewModelScope.launch { store.setWakeWordPhrase(phrase.trim()) }
    fun setContinuousConversation(enabled: Boolean) = viewModelScope.launch { store.setContinuousConversation(enabled) }
    fun setPrivateMode(enabled: Boolean) = viewModelScope.launch { store.setPrivateMode(enabled) }
    fun setTtsEnabled(enabled: Boolean) = viewModelScope.launch { store.setTtsEnabled(enabled) }
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { store.setAppLockEnabled(enabled) }

    fun saveApiKey(key: String) {
        container.setApiKey(key.trim().ifBlank { null })
    }

    fun testConnection(context: Context) {
        viewModelScope.launch {
            _connectionStatus.value = "Connecting…"
            _connectionStatus.value = try {
                val health = container.repository.health()
                "Connected — providers: ${health.providers.joinToString()}"
            } catch (e: Exception) {
                "Failed: ${e.message}"
            }
        }
    }

    fun notificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, "enabled_notification_listeners",
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        context.startActivity(android.content.Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}
