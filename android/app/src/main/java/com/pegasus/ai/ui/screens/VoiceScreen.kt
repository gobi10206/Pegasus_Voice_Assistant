package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pegasus.ai.ui.components.AiOrb
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.AssistantViewModel

@Composable
fun VoiceScreen(assistant: AssistantViewModel, onBack: () -> Unit) {
    val state by assistant.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ScreenHeader("Voice Assistant", onBack)
        AiOrb(listening = state.listening, thinking = state.thinking, size = 220.dp)

        StatusLine(
            when {
                state.listening -> "Listening… ${state.partialText}"
                state.thinking -> "Thinking…"
                else -> "Tap the microphone and say \"Hey Pegasus\""
            },
        )
        if (state.lastReply.isNotBlank()) {
            Text(state.lastReply, color = GoldenYellow, modifier = Modifier.padding(vertical = 12.dp))
        }
        state.error?.let { StatusLine("Error: $it") }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            IconButton(onClick = {
                if (state.listening) assistant.stopListening() else assistant.startListening()
            }) {
                Icon(Icons.Default.Mic, contentDescription = "Toggle listening", tint = GoldenYellow)
            }
            FilledTonalButton(onClick = { assistant.emergencyStop() }) {
                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = GoldenYellow)
                Text("Interrupt", modifier = Modifier.padding(start = 8.dp))
            }
        }
        StatusLine("Interrupt immediately silences speech and stops listening.")
    }
}
