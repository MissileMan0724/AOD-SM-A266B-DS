package com.aodclone.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.service.notification.StatusBarNotification
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView

/**
 * AOD görünümü: siyah zemin, kısık duvar kağıdı, büyük saat, tarih, pil yüzdesi ve bildirim ikonları.
 * Ekran yanmasını önlemek için içerik dakikada bir birkaç piksel kayar.
 */
class AodView(context: Context) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val screenW = resources.displayMetrics.widthPixels
    private val screenH = resources.displayMetrics.heightPixels
    private val tint = Themes.resolve(context)
    private val ticker = Handler(Looper.getMainLooper())

    private val content = LinearLayout(context)
    private val batteryView = TextView(context)
    private val iconRow = LinearLayout(context)

    private val shifts = arrayOf(0 to 0, 7 to 5, -7 to 9, 5 to -6, -9 to -4, 0 to 8, 8 to 0, -5 to 6)
    private var shiftIndex = 0

    private val shiftRunnable = object : Runnable {
        override fun run() {
            shiftIndex = (shiftIndex + 1) % shifts.size
            val (dx, dy) = shifts[shiftIndex]
            content.animate()
                .translationX(dx * density)
                .translationY(dy * density)
                .setDuration(2000)
                .start()
            ticker.postDelayed(this, 60_000L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            updateBattery(i)
        }
    }

    private val notifCallback: () -> Unit = { post { refreshIcons() } }

    init {
        setBackgroundColor(Color.BLACK)

        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
        val match = ViewGroup.LayoutParams.MATCH_PARENT

        val wp = WallpaperStore.load(context)
        if (wp != null) {
            val iv = ImageView(context)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(wp)
            iv.alpha = Prefs.wallpaperAlpha(context) / 100f
            addView(iv, FrameLayout.LayoutParams(match, match))
        }

        val clockPx = screenW * 0.23f * (Prefs.clockSize(context) / 100f)
        val face = Fonts.clock(context)

        val clock = TextClock(context)
        clock.format24Hour = "HH:mm"
        clock.format12Hour = "HH:mm"
        clock.typeface = face
        clock.includeFontPadding = false
        clock.setTextColor(tint)
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, clockPx)
        clock.gravity = Gravity.CENTER

        val date = TextClock(context)
        date.format24Hour = "d MMMM EEE"
        date.format12Hour = "d MMMM EEE"
        date.setTextColor(tint)
        date.alpha = 0.9f
        date.setTextSize(TypedValue.COMPLEX_UNIT_PX, clockPx * 0.2f)
        date.gravity = Gravity.CENTER

        batteryView.setTextColor(tint)
        batteryView.alpha = 0.75f
        batteryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        batteryView.gravity = Gravity.CENTER

        iconRow.orientation = LinearLayout.HORIZONTAL
        iconRow.gravity = Gravity.CENTER

        content.orientation = LinearLayout.VERTICAL
        content.gravity = Gravity.CENTER_HORIZONTAL
        content.addView(clock, LinearLayout.LayoutParams(wrap, wrap))
        content.addView(date, LinearLayout.LayoutParams(wrap, wrap).apply { topMargin = dp(6) })
        content.addView(batteryView, LinearLayout.LayoutParams(wrap, wrap).apply { topMargin = dp(10) })
        content.addView(iconRow, LinearLayout.LayoutParams(wrap, wrap).apply { topMargin = dp(18) })

        val lp = FrameLayout.LayoutParams(match, wrap, Gravity.TOP)
        lp.topMargin = (screenH * 0.12f).toInt()
        addView(content, lp)
    }

    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val sticky = context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        updateBattery(sticky)
        NotifService.listeners.add(notifCallback)
        refreshIcons()
        ticker.postDelayed(shiftRunnable, 60_000L)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
        }
        NotifService.listeners.remove(notifCallback)
        ticker.removeCallbacks(shiftRunnable)
    }

    private fun updateBattery(i: Intent?) {
        if (i == null) return
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        batteryView.text = if (charging) "%$pct · Şarj oluyor" else "%$pct"
    }

    private fun refreshIcons() {
        iconRow.removeAllViews()
        if (!Prefs.showIcons(context)) return
        val svc = NotifService.instance ?: return

        val list: List<StatusBarNotification> = try {
            svc.activeNotifications?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val seen = HashSet<String>()
        var shown = 0
        var extra = 0
        for (sbn in list) {
            if (sbn.isOngoing || sbn.packageName == context.packageName) continue
            if (!seen.add(sbn.packageName)) continue
            if (shown >= 6) {
                extra++
                continue
            }
            val drawable = try {
                sbn.notification.smallIcon?.loadDrawable(context)
            } catch (e: Exception) {
                null
            }
            if (drawable == null) continue
            val iv = ImageView(context)
            iv.setImageDrawable(drawable)
            iv.setColorFilter(tint)
            iv.layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                marginStart = dp(6)
                marginEnd = dp(6)
            }
            iconRow.addView(iv)
            shown++
        }
        if (extra > 0) {
            val t = TextView(context)
            t.text = "+$extra"
            t.setTextColor(tint)
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            iconRow.addView(t)
        }
    }
}
