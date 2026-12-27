package com.pegasus.ai.ui.vm

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PickedFile(val name: String, val uri: Uri)

/** Storage Access Framework based file picking — no broad storage permission needed. */
class FilesViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repository

    private val _files = MutableStateFlow<List<PickedFile>>(emptyList())
    val files: StateFlow<List<PickedFile>> = _files.asStateFlow()

    private val _summary = MutableStateFlow<String>("")
    val summary: StateFlow<String> = _summary.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun addFiles(files: List<PickedFile>) {
        _files.update { it + files }
    }

    fun remove(file: PickedFile) {
        _files.update { list -> list - file }
    }

    fun summarize(context: Context, file: PickedFile) {
        viewModelScope.launch {
            _busy.update { true }
            _error.update { null }
            try {
                if (file.name.lowercase().endsWith(".pdf")) {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() } ?: ByteArray(0)
                    }
                    _summary.value = repo.summarizeFile(file.name, bytes).summary
                    return@launch
                }
                val text = withContext(Dispatchers.IO) { readText(context, file.uri) }
                if (text.isBlank()) {
                    _error.value = "No text could be extracted from ${file.name} " +
                        "(scanned PDFs and images need on-device OCR or a vision provider)"
                    return@launch
                }
                val response = repo.summarize(file.name, text.take(12_000))
                _summary.value = response.summary
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _busy.update { false }
            }
        }
    }

    private fun readText(context: Context, uri: Uri): String = context.contentResolver
        .openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
}
