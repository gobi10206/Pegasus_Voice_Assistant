package com.pegasus.ai.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pegasus.ai.data.remote.TaskDto
import com.pegasus.ai.data.remote.TaskStepDto
import com.pegasus.ai.di.AppContainer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Autonomous agent task manager: plan, execute with confirmation gates, cancel, history. */
class AgentViewModel(container: AppContainer) : ViewModel() {
    private val agents = container.agentManager

    private val _tasks = MutableStateFlow<List<TaskDto>>(emptyList())
    val tasks: StateFlow<List<TaskDto>> = _tasks.asStateFlow()

    private val _progress = MutableStateFlow<List<String>>(emptyList())
    val progress: StateFlow<List<String>> = _progress.asStateFlow()

    private val _confirmationStep = MutableStateFlow<TaskStepDto?>(null)
    val confirmationStep: StateFlow<TaskStepDto?> = _confirmationStep.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var confirmationDeferred: CompletableDeferred<Boolean>? = null

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { _tasks.value = agents.listTasks() }
        }
    }

    fun plan(goal: String) {
        if (goal.isBlank()) return
        viewModelScope.launch {
            _busy.update { true }
            try {
                val task = agents.plan(goal)
                _tasks.update { listOf(task) + it }
                _progress.update { it + "Planned ${task.steps.size} steps for: $goal" }
            } catch (e: Exception) {
                _progress.update { it + "Planning failed: ${e.message}" }
            } finally {
                _busy.update { false }
            }
        }
    }

    fun execute(task: TaskDto) {
        viewModelScope.launch {
            _busy.update { true }
            try {
                val updated = agents.execute(
                    task = task,
                    onProgress = { _progress.update { log -> log + it } },
                    confirm = { step ->
                        _confirmationStep.update { step }
                        confirmationDeferred = CompletableDeferred()
                        confirmationDeferred!!.await()
                    },
                )
                _tasks.update { list -> list.map { if (it.id == updated.id) updated else it } }
            } catch (e: Exception) {
                _progress.update { it + "Task failed: ${e.message}" }
            } finally {
                _confirmationStep.update { null }
                _busy.update { false }
            }
        }
    }

    fun confirmStep(approved: Boolean) {
        confirmationDeferred?.complete(approved)
        confirmationDeferred = null
        _confirmationStep.update { null }
    }

    fun cancel(task: TaskDto) {
        viewModelScope.launch {
            runCatching {
                val updated = agents.cancel(task.id)
                _tasks.update { list -> list.map { if (it.id == updated.id) updated else it } }
            }
        }
    }
}
