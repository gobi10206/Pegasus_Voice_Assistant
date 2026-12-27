package com.pegasus.ai.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pegasus.ai.ui.vm.AgentViewModel
import com.pegasus.ai.ui.vm.AssistantViewModel
import com.pegasus.ai.ui.vm.HistoryViewModel
import com.pegasus.ai.ui.vm.MemoryViewModel
import com.pegasus.ai.ui.vm.SettingsViewModel
import com.pegasus.ai.ui.vm.FilesViewModel
import com.pegasus.ai.ui.vm.SearchViewModel

@Suppress("UNCHECKED_CAST")
class ViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AssistantViewModel::class.java) -> AssistantViewModel(container)
        modelClass.isAssignableFrom(MemoryViewModel::class.java) -> MemoryViewModel(container)
        modelClass.isAssignableFrom(AgentViewModel::class.java) -> AgentViewModel(container)
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container)
        modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(container)
        modelClass.isAssignableFrom(SearchViewModel::class.java) -> SearchViewModel(container)
        modelClass.isAssignableFrom(FilesViewModel::class.java) -> FilesViewModel(container)
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    } as T
}
