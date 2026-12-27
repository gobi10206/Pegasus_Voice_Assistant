package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pegasus.ai.data.local.ChatMessageEntity
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.theme.TextSecondary
import com.pegasus.ai.ui.vm.AssistantViewModel

@Composable
fun ChatScreen(assistant: AssistantViewModel, onBack: () -> Unit, privateMode: Boolean) {
    val messages by assistant.messages.collectAsState()
    val state by assistant.state.collectAsState()
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader(if (privateMode) "Chat — Private mode" else "Chat", onBack)
        if (privateMode) {
            StatusLine("Private mode: messages are not saved and no memory is sent.")
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(messages, key = { it.id }) { message -> ChatBubble(message) }
        }
        if (state.thinking) StatusLine("Pegasus is thinking…")
        state.error?.let { StatusLine("Error: $it") }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message Pegasus") },
            )
            IconButton(onClick = {
                assistant.sendText(input)
                input = ""
            }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = GoldenYellow)
            }
        }
        if (!privateMode) {
            TextButton(onClick = { assistant.clearAllMessagesForChat() }) { Text("Clear history") }
        } else {
            TextButton(onClick = { assistant.clearPrivateMessagesForChat() }) { Text("Delete private messages") }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessageEntity) {
    val isUser = message.role == "user"
    Text(
        text = message.content,
        color = if (isUser) GoldenYellow else TextSecondary,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = if (isUser) 48.dp else 4.dp),
    )
}
