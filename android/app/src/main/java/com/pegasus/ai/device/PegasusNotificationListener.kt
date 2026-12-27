package com.pegasus.ai.device

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.pegasus.ai.data.local.AppDatabase
import com.pegasus.ai.data.local.NotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Official, user-authorized notification reader.
 * The user must enable "Pegasus AI" in Android's Notification Listener settings.
 * Only the app package, title and text are stored locally — never message contents
 * from other apps beyond the notification ticker text, and nothing leaves the device.
 */
class PegasusNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val title = sbn.notification.extras.getString("android.title").orEmpty()
        val text = sbn.notification.extras.getString("android.text").orEmpty()
        if (title.isBlank() && text.isBlank()) return
        scope.launch {
            AppDatabase.get(this@PegasusNotificationListener).notificationDao().insert(
                NotificationEntity(
                    packageName = sbn.packageName,
                    title = title.take(200),
                    text = text.take(500),
                ),
            )
        }
    }
}
