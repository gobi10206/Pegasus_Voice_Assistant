package com.pegasus.ai.data.repository

import android.content.Context
import com.pegasus.ai.data.local.AppDatabase
import com.pegasus.ai.data.local.ChatMessageEntity
import com.pegasus.ai.data.local.MemoryFactEntity
import com.pegasus.ai.data.local.SettingsStore
import com.pegasus.ai.data.remote.ChatMessageDto
import com.pegasus.ai.data.remote.ChatRequest
import com.pegasus.ai.data.remote.ChatResponse
import com.pegasus.ai.data.remote.MemoryFactDto
import com.pegasus.ai.data.remote.PegasusApiClient
import com.pegasus.ai.security.SecurityManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Single entry point for conversation, memory and AI capabilities. */
class AssistantRepository(
    context: Context,
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val api: PegasusApiClient,
    private val security: SecurityManager,
) {
    private val appContext = context.applicationContext

    fun observeMessages(): Flow<List<ChatMessageEntity>> = db.chatMessageDao().observeAll()
    fun observeMemory(): Flow<List<MemoryFactEntity>> = db.memoryFactDao().observeAll()
    fun observeAudit() = db.auditLogDao().observeRecent()
    fun observeNotifications() = db.notificationDao().observeRecent()

    suspend fun currentSettings = settings.settings.first()

    suspend fun sendChatMessage(text: String): ChatResponse {
        val prefs = currentSettings
        val history = if (prefs.privateMode) emptyList() else db.chatMessageDao().observeAll()
            .first().takeLast(10).map { ChatMessageDto(it.role, it.content) }
        val memory = if (prefs.privateMode) emptyList() else db.memoryFactDao().approvedFacts()
            .map { MemoryFactDto(it.key, it.value) }
        val language = prefs.voiceLanguage.substringBefore('-')

        val response = api.chat(ChatRequest(text, history, memory, language))

        if (!prefs.privateMode) {
            db.chatMessageDao().insert(ChatMessageEntity(role = "user", content = text))
            db.chatMessageDao().insert(ChatMessageEntity(role = "assistant", content = response.reply))
        }
        return response
    }

    suspend fun addMemory(key: String, value: String) {
        db.memoryFactDao().insert(MemoryFactEntity(key = key, value = value))
        security.log(action = "memory_add", detail = key)
    }

    suspend fun deleteMemory(id: Long) = db.memoryFactDao().deleteById(id)
    suspend fun clearMemory() = db.memoryFactDao().clear()
    suspend fun clearPrivateMessages() = db.chatMessageDao().clearPrivate()
    suspend fun clearAllMessages() = db.chatMessageDao().clear()

    suspend fun search(query: String) = api.search(query)
    suspend fun summarize(filename: String, text: String) = api.summarize(filename, text)
    suspend fun summarizeFile(filename: String, content: ByteArray) = api.summarizeFile(filename, content)
    suspend fun health() = api.health()
}
