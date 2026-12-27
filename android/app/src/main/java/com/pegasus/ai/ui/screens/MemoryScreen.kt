package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.vm.MemoryViewModel

/** Long-term memory with full user control: review, add, delete, wipe. */
@Composable
fun MemoryScreen(viewModel: MemoryViewModel, onBack: () -> Unit) {
    val facts by viewModel.facts.collectAsState()
    var key by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("AI Memory", onBack)
        StatusLine("Facts the assistant may use as context. You can delete any of them at any time.")
        Row {
            OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Key") },
                modifier = Modifier.weight(1f))
            OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") },
                modifier = Modifier.weight(1f).padding(start = 8.dp))
        }
        TextButton(onClick = {
            if (key.isNotBlank() && value.isNotBlank()) {
                viewModel.add(key, value)
                key = ""
                value = ""
            }
        }) { Text("Save memory") }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(facts, key = { it.id }) { fact ->
                GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                            Text(fact.key, color = com.pegasus.ai.ui.theme.GoldenYellow)
                            Text(fact.value, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { viewModel.delete(fact.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete memory")
                        }
                    }
                }
            }
        }
        TextButton(onClick = { viewModel.clearAll() }) { Text("Delete all memory") }
    }
}
