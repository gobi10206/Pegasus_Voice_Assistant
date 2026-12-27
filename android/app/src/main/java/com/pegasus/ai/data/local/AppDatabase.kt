package com.pegasus.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryFactEntity::class,
        AuditEntryEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : androidx.room.RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryFactDao(): MemoryFactDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "pegasus.db",
            ).build().also { instance = it }
        }
    }
}
