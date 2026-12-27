package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pegasus.ai.data.remote.TaskDto
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.AgentViewModel

/** Autonomous agent task manager with confirmation gates, progress log and cancellation. */
@Composable
fun AgentScreen(viewModel: AgentViewModel, onBack: () -> Unit) {
    val tasks by viewModel.tasks.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val confirmationStep by viewModel.confirmationStep.collectAsState()
    val busy by viewModel.busy.collectAsState()
    var goal by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("AI Agent Tasks", onBack)
        StatusLine("Describe a goal. Pegasus plans steps, asks before sensitive actions, and logs everything.")
        Row {
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                label = { Text("Goal, e.g. 'search the latest AI news and open maps to Chennai'") },
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                viewModel.plan(goal)
                goal = ""
            }, enabled = !busy) { Text("Plan") }
        }
        if (busy) CircularProgressIndicator(modifier = Modifier.padding(8.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(tasks, key = { it.id }) { task -> TaskCard(task, viewModel) }
            if (progress.isNotEmpty()) {
                item {
                    GlassCard(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Execution log", color = GoldenYellow)
                            progress.takeLast(20).forEach { line ->
                                Text(line, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        TextButton(onClick = { viewModel.refresh() }) { Text("Refresh tasks") }
    }

    confirmationStep?.let { step ->
        AlertDialog(
            onDismissRequest = { viewModel.confirmStep(false) },
            title = { Text("Agent confirmation") },
            text = { Text("Allow this step?\n\n${step.title}\nTool: ${step.tool}") },
            confirmButton = { TextButton(onClick = { viewModel.confirmStep(true) }) { Text("Allow") } },
            dismissButton = { TextButton(onClick = { viewModel.confirmStep(false) }) { Text("Reject") } },
        )
    }
}

@Composable
private fun TaskCard(task: TaskDto, viewModel: AgentViewModel) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(task.goal, color = GoldenYellow)
            Text("Status: ${task.status}", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            task.steps.forEach { step ->
                Text("• ${step.title} [${step.status}]",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
            Row {
                if (task.status == "pending" || task.status == "confirmation_required") {
                    TextButton(onClick = { viewModel.execute(task) }) { Text("Execute") }
                }
                if (task.status != "done" && task.status != "cancelled") {
                    TextButton(onClick = { viewModel.cancel(task) }) { Text("Cancel") }
                }
            }
        }
    }
}
