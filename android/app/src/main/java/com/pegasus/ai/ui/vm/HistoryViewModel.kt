package com.pegasus.ai.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.local.AuditEntryEntity
import com.pegasus.ai.data.local.NotificationEntity
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repository

    val auditEntries: StateFlow<List<AuditEntryEntity>> = repo.observeAudit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
