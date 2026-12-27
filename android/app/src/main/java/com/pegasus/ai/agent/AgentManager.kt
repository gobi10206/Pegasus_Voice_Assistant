package com.pegasus.ai.agent

import com.pegasus.ai.data.remote.ChatRequest
import com.pegasus.ai.data.remote.PegasusApiClient
import com.pegasus.ai.data.remote.TaskDto
import com.pegasus.ai.data.remote.TaskStepDto
import com.pegasus.ai.device.DeviceCommandExecutor
import com.pegasus.ai.security.SecurityManager
import com.pegasus.ai.voice.VoiceCommandParser

/**
 * Autonomous task execution. The backend breaks a goal into steps; each step maps
 * to a real tool (device intent, web search or chat). Sensitive steps pause here
 * for explicit user confirmation, and every step result is reported back.
 */
class AgentManager(
    private val api: PegasusApiClient,
    private val executor: DeviceCommandExecutor,
    private val security: SecurityManager,
) {
    suspend fun plan(goal: String): TaskDto = api.planTask(goal)
    suspend fun listTasks(): List<TaskDto> = api.listTasks()
    suspend fun cancel(taskId: Long): TaskDto = api.cancelTask(taskId)

    suspend fun execute(
        task: TaskDto,
        onProgress: (String) -> Unit,
        confirm: suspend (TaskStepDto) -> Boolean,
    ): TaskDto {
        var current = task
        val steps = current.steps.map { it.copy(status = "pending") }.toMutableList()
        current = current.copy(steps = steps, status = "running")
        current = api.updateTaskStatus(current.id, "running", steps)

        for (index in steps.indices) {
            if (current.status == "cancelled") break
            val step = steps[index]
            if (step.requiresConfirmation && !confirm(step)) {
                steps[index] = step.copy(status = "rejected")
                current = api.updateTaskStatus(current.id, "confirmation_required", steps)
                onProgress("Step rejected by user: ${step.title}")
                continue
            }
            steps[index] = step.copy(status = "running")
            current = api.updateTaskStatus(current.id, "running", steps)
            val result = runStep(step)
            steps[index] = step.copy(status = "done")
            current = api.updateTaskStatus(current.id, current.status, steps)
            onProgress("${step.title} → $result")
            security.log("agent_step", "${current.id}:${step.title}: $result")
        }
        val finalStatus = if (current.status == "cancelled") "cancelled" else "done"
        return api.updateTaskStatus(current.id, finalStatus, steps)
    }

    private suspend fun runStep(step: TaskStepDto): String {
        val command = VoiceCommandParser.parse(step.title)
        executor.execute(command)?.let { return it }
        val response = api.chat(ChatRequest(message = step.title))
        return response.reply
    }
}
