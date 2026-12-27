package com.pegasus.ai.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.local.ChatMessageEntity
import com.pegasus.ai.di.AppContainer
import com.pegasus.ai.voice.CommandType
import com.pegasus.ai.voice.ParsedCommand
import com.pegasus.ai.voice.VoiceCommandParser
import com.pegasus.ai.voice.VoiceListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val listening: Boolean = false,
    val thinking: Boolean = false,
    val partialText: String = "",
    val lastReply: String = "",
    val error: String? = null,
    val pendingCommand: ParsedCommand? = null,
)

/** Shared by the Home, Voice and Chat screens (activity-scoped). */
class AssistantViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val executor = container.executor
    private val security = container.security
    private val voice = container.voiceEngine

    val messages: StateFlow<List<ChatMessageEntity>> = repo.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(AssistantUiState())
    val state: StateFlow<AssistantUiState> = _state.asStateFlow()

    fun sendText(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val command = VoiceCommandParser.parse(text)
            when (command.type) {
                CommandType.CHAT, CommandType.UNKNOWN -> sendChat(text)
                else -> if (executor.requiresConfirmation(command)) {
                    _state.update { it.copy(pendingCommand = command) }
                } else {
                    executeCommand(command)
                }
            }
        }
    }

    fun confirmPending() {
        val command = _state.value.pendingCommand ?: return
        _state.update { it.copy(pendingCommand = null) }
        executeCommand(command)
    }

    fun rejectPending() {
        val command = _state.value.pendingCommand ?: return
        _state.update { it.copy(pendingCommand = null, lastReply = "Action cancelled") }
        viewModelScope.launch { security.log("action_rejected", command.type.name) }
    }

    private fun executeCommand(command: ParsedCommand) {
        viewModelScope.launch {
            _state.update { it.copy(thinking = true, error = null) }
            try {
                val result = executor.execute(command)
                if (result != null) {
                    _state.update { it.copy(lastReply = result, thinking = false) }
                    speak(result)
                    security.log("device_action", "${command.type.name}: ${command.argument}")
                } else {
                    sendChat(command.argument.ifBlank { "Hello Pegasus" })
                }
            } catch (e: Exception) {
                _state.update { it.copy(thinking = false, error = e.message ?: "Action failed") }
            }
        }
    }

    private suspend fun sendChat(text: String) {
        _state.update { it.copy(thinking = true, error = null) }
        try {
            val response = repo.sendChatMessage(text)
            _state.update { it.copy(lastReply = response.reply, thinking = false) }
            speak(response.reply)
            security.log("chat", text.take(120))
        } catch (e: Exception) {
            _state.update { it.copy(thinking = false, error = e.message ?: "Could not reach Pegasus AI") }
        }
    }

    fun startListening() {
        viewModelScope.launch {
            val language = repo.currentSettings.voiceLanguage
            _state.update { it.copy(listening = true, partialText = "", error = null) }
            voice.startListening(language, object : VoiceListener {
            override fun onPartial(text: String) {
                _state.update { it.copy(partialText = text) }
            }

            override fun onResult(text: String) {
                _state.update { it.copy(listening = false, partialText = "") }
                sendText(text)
            }

                override fun onError(message: String) {
                    _state.update { it.copy(listening = false, error = message) }
                }
            })
        }
    }

    fun stopListening() {
        voice.stopListening()
        _state.update { it.copy(listening = false) }
    }

    fun speak(text: String) {
        viewModelScope.launch {
            voice.speak(text, repo.currentSettings.ttsEnabled)
        }
    }

    fun clearAllMessagesForChat() {
        viewModelScope.launch { repo.clearAllMessages() }
    }

    fun clearPrivateMessagesForChat() {
        viewModelScope.launch { repo.clearPrivateMessages() }
    }

    /** Emergency stop: silence TTS, halt listening, cancel pending confirmation. */
    fun emergencyStop() {
        voice.interrupt()
        _state.update { AssistantUiState(lastReply = "Stopped") }
        viewModelScope.launch { security.log("emergency_stop", "voice and tasks interrupted") }
    }

    override fun onCleared() {
        voice.shutdown()
        super.onCleared()
    }
}
