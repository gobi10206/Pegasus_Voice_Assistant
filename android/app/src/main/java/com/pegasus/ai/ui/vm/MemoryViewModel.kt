package com.pegasus.ai.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.local.MemoryFactEntity
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MemoryViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repository

    val facts: StateFlow<List<MemoryFactEntity>> = repo.observeMemory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(key: String, value: String) {
        viewModelScope.launch {
            repo.addMemory(key.trim(), value.trim())
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repo.deleteMemory(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repo.clearMemory() }
    }
}
