package com.pegasus.ai.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.remote.SearchResultDto
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SearchViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repository

    private val _results = MutableStateFlow<List<SearchResultDto>>(emptyList())
    val results: StateFlow<List<SearchResultDto>> = _results.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _searching.update { true }
            _error.update { null }
            try {
                _results.value = repo.search(query).results
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _searching.update { false }
            }
        }
    }
}
