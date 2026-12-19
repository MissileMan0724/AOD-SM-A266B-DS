package com.aodclone.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArraySet

/** Bildirim erişimi: AOD'de gösterilecek bildirim ikonlarını sağlar. */
class NotifService : NotificationListenerService() {

    companion object {
        @Volatile
        var instance: NotifService? = null

        val listeners = CopyOnWriteArraySet<() -> Unit>()

        fun changed() {
            for (l in listeners) l()
        }
    }

    override fun onListenerConnected() {
        instance = this
        changed()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        changed()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        changed()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        changed()
    }
}
