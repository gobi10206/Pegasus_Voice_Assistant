package com.pegasus.ai.device

import android.content.Context
import com.pegasus.ai.data.remote.PegasusApiClient
import com.pegasus.ai.voice.CommandType
import com.pegasus.ai.voice.ParsedCommand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Executes parsed offline voice commands on the device. Returns a spoken/result summary,
 * or null when the command is a chat request instead of a device action. */
class DeviceCommandExecutor(
    private val context: Context,
    private val api: PegasusApiClient,
) {
    fun requiresConfirmation(command: ParsedCommand): Boolean =
        command.type in setOf(CommandType.DIAL, CommandType.SMS, CommandType.ALARM, CommandType.TIMER)

    suspend fun execute(command: ParsedCommand): String? {
        if (command.type.name == "BLUETOOTH_SETTINGS") {
            DeviceActions.openBluetoothSettings(context)
            return "Opening Bluetooth settings"
        }
        return when (command.type) {
            CommandType.BATTERY -> batterySummary()
            CommandType.TIME -> SimpleDateFormat("EEEE, MMMM d, h:mm a", Locale.getDefault()).format(Date())
            CommandType.VOLUME_UP -> {
                DeviceActions.adjustVolume(context, android.media.AudioManager.ADJUST_RAISE)
                "Volume increased"
            }
            CommandType.VOLUME_DOWN -> {
                DeviceActions.adjustVolume(context, android.media.AudioManager.ADJUST_LOWER)
                "Volume decreased"
            }
            CommandType.WIFI_SETTINGS -> {
                DeviceActions.openWifiSettings(context)
                "Opening Wi-Fi settings"
            }
            CommandType.MAPS -> {
                DeviceActions.openMaps(context, command.argument)
                "Opening maps for ${command.argument}"
            }
            CommandType.SEARCH -> searchSummary(command.argument)
            CommandType.DIAL -> {
                val number = command.argument.filter { it.isDigit() || it == '+' }
                if (number.isBlank()) DeviceActions.dial(context) else DeviceActions.dial(context, number)
                "Opening the dialer"
            }
            CommandType.SMS -> {
                val number = command.argument.filter { it.isDigit() || it == '+' }
                DeviceActions.composeSms(context, number.ifBlank { null })
                "Opening the message composer"
            }
            CommandType.OPEN_APP -> {
                DeviceActions.openApp(context, command.argument)
                "Opening app"
            }
            CommandType.ALARM -> alarmSummary(command.argument)
            CommandType.TIMER -> {
                val minutes = command.argument.toIntOrNull() ?: 5
                DeviceActions.setTimer(context, minutes)
                "Timer set for $minutes minutes"
            }
            CommandType.CHAT, CommandType.UNKNOWN -> null
            else -> null
        }
    }

    private fun batterySummary(): String {
        val level = DeviceActions.batteryLevel(context)
        val charging = if (DeviceActions.isCharging(context)) "charging" else "not charging"
        return "Battery is at $level percent, $charging"
    }

    private suspend fun searchSummary(query: String): String {
        val response = api.search(query)
        return if (response.results.isEmpty()) {
            "No web results found for $query"
        } else {
            "Found ${response.results.size} results. Top result: ${response.results.first().title}"
        }
    }

    private fun alarmSummary(argument: String): String {
        val parts = argument.split("|")
        val timeParts = parts[0].split(":")
        val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 7
        val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val message = parts.getOrNull(1)?.ifBlank { "Pegasus alarm" } ?: "Pegasus alarm"
        DeviceActions.setAlarm(context, message, hour, minute)
        return "Alarm set for %02d:%02d".format(hour, minute)
    }
}
