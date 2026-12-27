package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pegasus.ai.data.local.ChatMessageEntity
import com.pegasus.ai.device.DeviceActions
import com.pegasus.ai.ui.components.AiOrb
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.AssistantViewModel

@Composable
fun HomeScreen(
    assistant: AssistantViewModel,
    battery: Int,
    connectivity: String,
    onNavigate: (String) -> Unit,
) {
    val context = LocalContext.current
    val state by assistant.state.collectAsState()
    val messages by assistant.messages.collectAsState()
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("PEGASUS AI", style = MaterialTheme.typography.titleLarge, color = GoldenYellow)
        StatusLine("Battery $battery%  •  $connectivity")

        AiOrb(listening = state.listening, thinking = state.thinking, modifier = Modifier.padding(vertical = 12.dp))

        if (state.listening) StatusLine("Listening… ${state.partialText}")
        if (state.thinking) StatusLine("Pegasus is thinking…")
        if (state.lastReply.isNotBlank()) {
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(state.lastReply, modifier = Modifier.padding(12.dp), color = GoldenYellow)
            }
        }
        state.error?.let { StatusLine("Error: $it") }

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Think. Speak. Command.") },
                singleLine = true,
            )
            IconButton(onClick = {
                assistant.sendText(input)
                input = ""
            }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = GoldenYellow)
            }
            IconButton(onClick = {
                if (state.listening) assistant.stopListening() else assistant.startListening()
            }) {
                Icon(Icons.Default.Mic, contentDescription = "Microphone", tint = GoldenYellow)
            }
        }

        Text("Quick actions", style = MaterialTheme.typography.titleSmall, color = GoldenYellow,
            modifier = Modifier.align(Alignment.Start).padding(top = 12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Call", "Message", "Maps", "Camera", "Search", "Alarm")) { action ->
                FilledTonalButton(onClick = {
                    when (action) {
                        "Call" -> DeviceActions.dial(context)
                        "Message" -> DeviceActions.composeSms(context)
                        "Maps" -> runCatching { DeviceActions.openApp(context, "com.google.android.apps.maps") }
                            .onFailure { DeviceActions.openMaps(context, "") }
                        "Camera" -> DeviceActions.launchCamera(context)
                        "Search" -> onNavigate("search")
                        "Alarm" -> onNavigate("automation")
                    }
                }) { Text(action) }
            }
        }

        Text("Recent conversations", style = MaterialTheme.typography.titleSmall, color = GoldenYellow,
            modifier = Modifier.align(Alignment.Start).padding(top = 12.dp))
        messages.takeLast(4).forEach { message ->
            Text(
                text = "${if (message.role == "user") "You" else "Pegasus"}: ${message.content}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
        if (messages.isEmpty()) StatusLine("No conversations yet — say \"Hey Pegasus\" or type below.")

        Text("Explore", style = MaterialTheme.typography.titleSmall, color = GoldenYellow,
            modifier = Modifier.align(Alignment.Start).padding(top = 12.dp))
        val links = listOf(
            "Chat" to "chat", "Voice" to "voice", "Memory" to "memory", "Apps" to "apps",
            "Automation" to "automation", "Agent" to "agent", "Search" to "search",
            "Files" to "files", "Voice setup" to "voice_settings", "History" to "history",
            "Settings" to "settings",
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(links) { (label, route) ->
                TextButton(onClick = { onNavigate(route) }) { Text(label) }
            }
        }
    }

    state.pendingCommand?.let { command ->
        AlertDialog(
            onDismissRequest = { assistant.rejectPending() },
            title = { Text("Confirm action") },
            text = { Text("Pegasus wants to perform: ${command.type.name} ${command.argument}. Continue?") },
            confirmButton = { TextButton(onClick = { assistant.confirmPending() }) { Text("Allow") } },
            dismissButton = { TextButton(onClick = { assistant.rejectPending() }) { Text("Cancel") } },
        )
    }
}
