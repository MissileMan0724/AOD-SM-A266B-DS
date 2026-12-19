package com.aodclone.app

import android.app.Activity
import android.app.NotificationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowManager

/** Tam ekran AOD: ekranı açık tutar, çok kısık parlaklıkta siyah zeminde saat gösterir. Dokununca kapanır. */
class AodActivity : Activity() {

    companion object {
        const val NOTIF_ID = 4242
        const val EXTRA_AUTO = "auto"

        @Volatile
        var current: AodActivity? = null
    }

    private val ui = Handler(Looper.getMainLooper())

    private val scheduleCheck = object : Runnable {
        override fun run() {
            if (!Schedule.inActiveHours(this@AodActivity)) {
                finish()
            } else {
                ui.postDelayed(this, 60_000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = this

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val lp = window.attributes
        lp.screenBrightness = Prefs.brightness(this) / 100f
        window.attributes = lp

        val view = AodView(this)
        view.setOnClickListener { finish() }
        setContentView(view)

        getSystemService(NotificationManager::class.java)!!.cancel(NOTIF_ID)

        // Otomatik başlatıldıysa, aktif saat aralığı bitince kendiliğinden kapansın.
        if (intent?.getBooleanExtra(EXTRA_AUTO, false) == true) {
            ui.postDelayed(scheduleCheck, 60_000L)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.insetsController?.hide(WindowInsets.Type.systemBars())
    }

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        if (current === this) current = null
        getSystemService(NotificationManager::class.java)!!.cancel(NOTIF_ID)
        super.onDestroy()
    }
}
