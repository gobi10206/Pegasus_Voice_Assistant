package com.pegasus.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pegasus.ai.device.DeviceActions
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.SearchViewModel

@Composable
fun WebSearchScreen(viewModel: SearchViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val results by viewModel.results.collectAsState()
    val searching by viewModel.searching.collectAsState()
    val error by viewModel.error.collectAsState()
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("Web Search", onBack)
        Row {
            OutlinedTextField(value = query, onValueChange = { query = it },
                label = { Text("Search the web") }, modifier = Modifier.weight(1f))
            Button(onClick = { viewModel.search(query) }, enabled = query.isNotBlank() && !searching) {
                Text("Search")
            }
        }
        if (searching) CircularProgressIndicator(modifier = Modifier.padding(8.dp))
        error?.let { StatusLine("Search failed: $it") }
        LazyColumn {
            items(results) { result ->
                GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                    DeviceActions.openBrowser(context, result.url)
                }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(result.title, color = GoldenYellow, style = MaterialTheme.typography.titleSmall)
                        Text(result.snippet, style = MaterialTheme.typography.bodySmall)
                        Text(result.url, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (results.isEmpty() && !searching) {
            StatusLine("Results come from the PEGASUS AI backend (Wikipedia / DuckDuckGo). Tap a result to open it.")
        }
    }
}
