package com.aodclone.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/**
 * Ekran kapanınca AOD'yi açar. Güç tuşuyla AOD açıkken ekran kapatılırsa AOD'yi kapatır
 * (ekran gerçekten kapalı kalır).
 */
class AodService : Service() {

    companion object {
        private const val CHANNEL_SERVICE = "aod_service"
        private const val CHANNEL_SHOW = "aod_show"

        fun start(c: Context) {
            c.startForegroundService(Intent(c, AodService::class.java))
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, AodService::class.java))
        }
    }

    private val ui = Handler(Looper.getMainLooper())

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) onScreenOff()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)!!
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SERVICE, "AOD servisi", NotificationManager.IMPORTANCE_MIN)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SHOW, "AOD gösterimi", NotificationManager.IMPORTANCE_HIGH)
        )

        val n = Notification.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_stat_aod)
            .setContentTitle("AOD Saat açık")
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }

        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: Exception) {
        }
        super.onDestroy()
    }

    private fun onScreenOff() {
        if (!Prefs.autoStart(this)) return

        val open = AodActivity.current
        if (open != null) {
            // AOD açıkken ekran kapandı: kullanıcı güç tuşuna bastı. AOD'yi kapat, ekran kapalı kalsın.
            open.finish()
            return
        }

        if (!Schedule.inActiveHours(this)) return
        if (Prefs.chargingOnly(this) && !getSystemService(BatteryManager::class.java)!!.isCharging) return

        ui.postDelayed({ launch() }, 500L)
    }

    private fun launch() {
        if (AodActivity.current != null) return

        val intent = Intent(this, AodActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            .putExtra(AodActivity.EXTRA_AUTO, true)

        try {
            startActivity(intent)
        } catch (e: Exception) {
        }

        // Arka plandan açılma engellendiyse yedek yol: tam ekran bildirim.
        ui.postDelayed({
            if (AodActivity.current == null) postFullScreen(intent)
        }, 900L)
    }

    private fun postFullScreen(intent: Intent) {
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, CHANNEL_SHOW)
            .setSmallIcon(R.drawable.ic_stat_aod)
            .setContentTitle("AOD")
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java)!!.notify(AodActivity.NOTIF_ID, n)
    }
}
