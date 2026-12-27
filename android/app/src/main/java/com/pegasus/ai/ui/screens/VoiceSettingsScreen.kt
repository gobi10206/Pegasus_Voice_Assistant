package com.pegasus.ai.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.SettingsViewModel
import com.pegasus.ai.voice.WakeWordService

@Composable
fun VoiceSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    var phrase by remember { mutableStateOf(settings.wakeWordPhrase) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        ScreenHeader("Voice & Language", onBack)

        LanguageSelector(settings.voiceLanguage) { viewModel.setVoiceLanguage(it) }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Voice", modifier = Modifier.weight(1f))
            listOf("female", "male").forEach { gender ->
                Button(onClick = { viewModel.setVoiceGender(gender) }, enabled = settings.voiceGender != gender) {
                    Text(gender)
                }
            }
        }
        ToggleRow("Text-to-speech answers", settings.ttsEnabled) { viewModel.setTtsEnabled(it) }
        ToggleRow("Continuous conversation", settings.continuousConversation) {
            viewModel.setContinuousConversation(it)
        }

        Section("Wake word")
        ToggleRow("Wake-word listener (foreground service)", settings.wakeWordEnabled) { enabled ->
            viewModel.setWakeWordEnabled(enabled)
            if (enabled) WakeWordService.start(context) else WakeWordService.stop(context)
        }
        OutlinedTextField(value = phrase, onValueChange = { phrase = it },
            label = { Text("Wake phrase") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { viewModel.setWakeWordPhrase(phrase) }) { Text("Save phrase") }
        StatusLine("The wake-word service runs only while you enable it and shows a persistent notification. " +
            "Always-on microphones drain battery — turn it off when not needed.")
        Button(onClick = { WakeWordService.start(context) }) { Text("Start listener now") }
        Button(onClick = { WakeWordService.stop(context) }) { Text("Stop listener") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSelector(current: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val languages = mapOf("en-US" to "English (US)", "ta-IN" to "தமிழ் (Tamil)")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = languages[current] ?: current,
            onValueChange = {},
            readOnly = true,
            label = { Text("Language") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            languages.forEach { (tag, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    onSelect(tag)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Section(title: String) {
    Text(title, color = GoldenYellow,
        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}
