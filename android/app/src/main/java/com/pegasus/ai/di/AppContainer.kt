package com.pegasus.ai.di

import android.content.Context
import com.pegasus.ai.agent.AgentManager
import com.pegasus.ai.data.local.AppDatabase
import com.pegasus.ai.data.local.SettingsStore
import com.pegasus.ai.data.remote.PegasusApiClient
import com.pegasus.ai.data.repository.AssistantRepository
import com.pegasus.ai.device.DeviceCommandExecutor
import com.pegasus.ai.security.SecurityManager
import com.pegasus.ai.voice.VoiceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Minimal hand-rolled dependency container (no codegen plugins required). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val db: AppDatabase = AppDatabase.get(appContext)
    val settingsStore = SettingsStore(appContext)
    val security = SecurityManager(appContext)
    val api = PegasusApiClient()
    val repository = AssistantRepository(appContext, db, settingsStore, api, security)
    val executor = DeviceCommandExecutor(appContext, api)
    val agentManager = AgentManager(api, executor, security)
    val voiceEngine: VoiceEngine by lazy { VoiceEngine(appContext) }

    init {
        scope.launch {
            settingsStore.settings.collect { prefs ->
                api.baseUrl = prefs.backendUrl
            }
        }
        scope.launch {
            api.apiKey = security.apiKey
        }
    }

    fun setApiKey(key: String?) {
        security.apiKey = key
        api.apiKey = key
    }

    suspend fun refreshVoiceEngine() {
        val prefs = settingsStore.settings.first()
        voiceEngine.currentLanguage = prefs.voiceLanguage
        voiceEngine.voiceGender = prefs.voiceGender
    }
}
