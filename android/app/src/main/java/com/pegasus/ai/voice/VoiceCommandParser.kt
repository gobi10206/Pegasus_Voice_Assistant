package com.pegasus.ai.voice

enum class CommandType {
    DIAL, SMS, OPEN_APP, ALARM, TIMER, VOLUME_UP, VOLUME_DOWN,
    WIFI_SETTINGS, BLUETOOTH_SETTINGS, MAPS, SEARCH, BATTERY, TIME, CHAT, UNKNOWN,
}

data class ParsedCommand(val type: CommandType, val argument: String = "")

/**
 * Offline parser for voice commands that map to on-device actions.
 * Anything it does not understand is forwarded to the AI backend as a normal chat.
 */
object VoiceCommandParser {
    private val appPackages = mapOf(
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "youtube" to "com.google.android.youtube",
        "maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "phone" to "com.android.dialer",
        "messages" to "com.google.android.apps.messaging",
        "camera" to "com.android.camera2",
        "settings" to "com.android.settings",
        "play store" to "com.android.vending",
        "instagram" to "com.instagram.android",
        "facebook" to "com.facebook.katana",
    )

    fun parse(rawText: String): ParsedCommand {
        val text = rawText.trim().lowercase()
        val withoutPrefix = listOf("hey pegasus", "pegasus", "ok pegasus")
            .firstOrNull { text.startsWith(it) }
            ?.let { text.removePrefix(it).trim() } ?: text

        if (withoutPrefix.contains("battery")) return ParsedCommand(CommandType.BATTERY)
        if (withoutPrefix.contains("time") || withoutPrefix.contains("date")) {
            return ParsedCommand(CommandType.TIME)
        }
        if (withoutPrefix.startsWith("volume up") || withoutPrefix.contains("increase volume")) {
            return ParsedCommand(CommandType.VOLUME_UP)
        }
        if (withoutPrefix.startsWith("volume down") || withoutPrefix.contains("decrease volume")) {
            return ParsedCommand(CommandType.VOLUME_DOWN)
        }
        if (withoutPrefix.contains("wi-fi") || withoutPrefix.contains("wifi")) {
            return ParsedCommand(CommandType.WIFI_SETTINGS)
        }
        if (withoutPrefix.contains("bluetooth")) return ParsedCommand(CommandType.BLUETOOTH_SETTINGS)
        if (withoutPrefix.startsWith("timer") || withoutPrefix.contains("set a timer")) {
            val minutes = Regex("(\\d+)").find(withoutPrefix)?.value?.toIntOrNull() ?: 5
            return ParsedCommand(CommandType.TIMER, minutes.toString())
        }
        if (withoutPrefix.contains("alarm") || withoutPrefix.contains("wake me")) {
            val time = Regex("(\\d{1,2})[:.](\\d{2})").find(withoutPrefix)
            val message = withoutPrefix.replace(Regex("alarm|wake me|set"), "").trim()
            return ParsedCommand(CommandType.ALARM, "${time?.groupValues?.get(1)}:${time?.groupValues?.get(2)}|$message")
        }
        if (withoutPrefix.startsWith("call ") || withoutPrefix.startsWith("dial ")) {
            return ParsedCommand(CommandType.DIAL, withoutPrefix.substringAfter(" ").trim())
        }
        if (withoutPrefix.startsWith("sms ") || withoutPrefix.startsWith("message ") || withoutPrefix.startsWith("text ")) {
            return ParsedCommand(CommandType.SMS, withoutPrefix.substringAfter(" ").trim())
        }
        if (withoutPrefix.startsWith("navigate to") || withoutPrefix.startsWith("directions to") || withoutPrefix.startsWith("maps ")) {
            return ParsedCommand(CommandType.MAPS,
                withoutPrefix.replace(Regex("navigate to|directions to|maps"), "").trim())
        }
        if (withoutPrefix.startsWith("open ") || withoutPrefix.startsWith("launch ")) {
            val appName = withoutPrefix.substringAfter(" ").trim()
            appPackages[appName]?.let { return ParsedCommand(CommandType.OPEN_APP, it) }
            return ParsedCommand(CommandType.UNKNOWN)
        }
        if (withoutPrefix.startsWith("search") || withoutPrefix.startsWith("find")) {
            return ParsedCommand(CommandType.SEARCH,
                withoutPrefix.replace(Regex("search|find"), "").trim())
        }
        return if (withoutPrefix.isBlank()) ParsedCommand(CommandType.UNKNOWN)
        else ParsedCommand(CommandType.CHAT, rawText.trim())
    }
}
