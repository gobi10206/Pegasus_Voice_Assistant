package com.pegasus.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.FilesViewModel
import com.pegasus.ai.ui.vm.PickedFile

/** File manager: pick documents with the system file picker (SAF), summarize text documents. */
@Composable
fun FilesScreen(viewModel: FilesViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val files by viewModel.files.collectAsState()
    val summary by viewModel.summary.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.addFiles(uris.map { uri ->
            val name = context.contentResolver.query(
                uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment.orEmpty()
            PickedFile(name, uri)
        })
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("File Manager", onBack)
        StatusLine("Files stay on your device. Only the text you approve is sent for summarization.")
        Button(onClick = { picker.launch(arrayOf("text/plain", "application/pdf")) }) {
            Text("Pick documents")
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(files) { file ->
                GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(12.dp)) {
                            Text(file.name, color = GoldenYellow)
                        }
                        Button(onClick = { viewModel.summarize(context, file) }, enabled = !busy) {
                            Text(if (busy) "Working…" else "Summarize")
                        }
                        IconButton(onClick = { viewModel.remove(file) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
        error?.let { StatusLine("Error: $it") }
        if (summary.isNotBlank()) {
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Summary", color = GoldenYellow)
                    Text(summary)
                }
            }
        }
    }
}
