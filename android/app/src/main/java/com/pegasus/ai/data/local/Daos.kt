package com.pegasus.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clear()

    @Query("DELETE FROM chat_messages WHERE privateMode = 1")
    suspend fun clearPrivate()
}

@Dao
interface MemoryFactDao {
    @Query("SELECT * FROM memory_facts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts WHERE userApproved = 1 ORDER BY createdAt DESC LIMIT 20")
    suspend fun approvedFacts(): List<MemoryFactEntity>

    @Insert
    suspend fun insert(fact: MemoryFactEntity)

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memory_facts")
    suspend fun clear()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_log ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<AuditEntryEntity>>

    @Insert
    suspend fun insert(entry: AuditEntryEntity)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<NotificationEntity>>

    @Insert
    suspend fun insert(notification: NotificationEntity)
}
