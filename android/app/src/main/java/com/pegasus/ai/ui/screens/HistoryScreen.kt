package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pegasus.ai.ui.theme.GlassCard
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Activity & execution history: security audit log and authorized notification reader. */
@Composable
fun HistoryScreen(viewModel: HistoryViewModel, onBack: () -> Unit) {
    val audit by viewModel.auditEntries.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val timeFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("Activity & History", onBack)
        LazyColumn {
            item { StatusLine("Security audit log (latest first)") }
            items(audit) { entry ->
                GlassCard(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${entry.action} — ${entry.detail}", style = MaterialTheme.typography.bodySmall)
                        Text(timeFormat.format(Date(entry.createdAt)), style = MaterialTheme.typography.bodySmall,
                            color = GoldenYellow)
                    }
                }
            }
            item { StatusLine("Recent notifications (stored only on this device)") }
            items(notifications) { notification ->
                Text("${notification.packageName}: ${notification.title} ${notification.text}",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
            }
            if (audit.isEmpty() && notifications.isEmpty()) {
                item { StatusLine("No activity recorded yet.") }
            }
        }
    }
}
