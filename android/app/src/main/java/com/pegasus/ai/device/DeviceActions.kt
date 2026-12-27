package com.pegasus.ai.device

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.core.content.ContextCompat

/**
 * Device integrations built exclusively on official Android APIs:
 * intents, AudioManager, ClipboardManager, ConnectivityManager, BatteryManager.
 * No security or permission mechanism is bypassed. Actions that can change
 * device state outside Pegasus (calls, messages, settings windows) open the
 * system's own confirmation UI instead of executing silently.
 */
object DeviceActions {

    fun dial(context: Context, phoneNumber: String? = null) {
        val intent = Intent(Intent.ACTION_DIAL, phoneNumber?.let { Uri.parse("tel:$it") })
        context.startActivity(intent)
    }

    /** Contact picker intent — contacts are only read after the user picks one. */
    fun pickContactIntent(): Intent = Intent(Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    /** Compose-only SMS. Android shows the message for the user to review and send. */
    fun composeSms(context: Context, phoneNumber: String? = null, body: String? = null) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phoneNumber.orEmpty()}"))
        body?.let { intent.putExtra("sms_body", it) }
        context.startActivity(intent)
    }

    fun openWhatsApp(context: Context) {
        try {
            context.packageManager.getPackageInfo("com.whatsapp", 0)
            context.startActivity(context.packageManager.getLaunchIntentForPackage("com.whatsapp"))
        } catch (e: Exception) {
            openBrowser(context, "https://www.whatsapp.com/download")
        }
    }

    /** Prepares a message: copies it to the clipboard and opens WhatsApp for the user to paste. */
    fun prepareWhatsAppMessage(context: Context, text: String) {
        setClipboard(context, text)
        openWhatsApp(context)
        Toast.makeText(context, "Message copied — paste it in the chat", Toast.LENGTH_LONG).show()
    }

    fun openApp(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: throw ActivityNotFoundException("App not installed or not launchable: $packageName")
        context.startActivity(intent)
    }

    fun launchCamera(context: Context) {
        context.startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
    }

    fun setAlarm(context: Context, message: String, hour: Int, minute: Int) {
        context.startActivity(Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_MESSAGE, message)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute))
    }

    fun setTimer(context: Context, minutes: Int) {
        context.startActivity(Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "Pegasus timer")
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60))
    }

    fun adjustVolume(context: Context, direction: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        @Suppress("DEPRECATION")
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
    }

    fun openWifiSettings(context: Context) = context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
    fun openBluetoothSettings(context: Context) = context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openDisplaySettings(context: Context) = context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openSoundSettings(context: Context) = context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))

    fun openAppSettings(context: Context, packageName: String = context.packageName) {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")))
    }

    fun openMaps(context: Context, query: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")))
    }

    fun openBrowser(context: Context, url: String) {
        val normalized = if (url.startsWith("http")) url else "https://$url"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    }

    fun shareText(context: Context, text: String) {
        context.startActivity(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        })
    }

    fun setClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Pegasus", text))
    }

    fun readClipboard(context: Context): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    }

    fun batteryLevel(context: Context): Int {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    fun isCharging(context: Context): Boolean {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_CHARGING
    }

    fun connectivity(context: Context): String {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "Offline"
        val caps = manager.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            else -> "Connected"
        }
    }

    /** Last known location — only after the user grants location permission. */
    fun lastLocation(context: Context): Pair<Double, Double>? {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_FINE_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        val providers = locationManager.getProviders(true)
        var best: android.location.Location? = null
        for (provider in providers) {
            try {
                val location = locationManager.getLastKnownLocation(provider)
                if (location != null && (best == null || location.time > best.time)) best = location
            } catch (e: SecurityException) {
                return null
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    fun voiceSearchIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
    }
}
