package com.aodclone.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import java.util.Calendar

object Prefs {
    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("aod_prefs", Context.MODE_PRIVATE)

    private fun getBool(c: Context, k: String, d: Boolean) = sp(c).getBoolean(k, d)
    private fun getInt(c: Context, k: String, d: Int) = sp(c).getInt(k, d)
    private fun put(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean(k, v).apply()
    private fun put(c: Context, k: String, v: Int) = sp(c).edit().putInt(k, v).apply()

    fun autoStart(c: Context) = getBool(c, "auto", false)
    fun setAutoStart(c: Context, v: Boolean) = put(c, "auto", v)

    fun chargingOnly(c: Context) = getBool(c, "charging_only", false)
    fun setChargingOnly(c: Context, v: Boolean) = put(c, "charging_only", v)

    fun showIcons(c: Context) = getBool(c, "icons", true)
    fun setShowIcons(c: Context, v: Boolean) = put(c, "icons", v)

    fun startHour(c: Context) = getInt(c, "start_hour", 7)
    fun setStartHour(c: Context, v: Int) = put(c, "start_hour", v)
    fun endHour(c: Context) = getInt(c, "end_hour", 23)
    fun setEndHour(c: Context, v: Int) = put(c, "end_hour", v)

    /** Yüzde, 1..40 */
    fun brightness(c: Context) = getInt(c, "brightness", 4)
    fun setBrightness(c: Context, v: Int) = put(c, "brightness", v)

    /** Duvar kağıdı görünürlüğü, yüzde 0..50 */
    fun wallpaperAlpha(c: Context) = getInt(c, "wp_alpha", 14)
    fun setWallpaperAlpha(c: Context, v: Int) = put(c, "wp_alpha", v)

    /** Saat boyutu, yüzde 70..130 */
    fun clockSize(c: Context) = getInt(c, "clock_size", 100)
    fun setClockSize(c: Context, v: Int) = put(c, "clock_size", v)

    fun colorIndex(c: Context) = getInt(c, "color_index", 0)
    fun setColorIndex(c: Context, v: Int) = put(c, "color_index", v)

    fun accent(c: Context) = getInt(c, "accent", Color.parseColor("#DDEFE8"))
    fun setAccent(c: Context, v: Int) = put(c, "accent", v)
}

object Themes {
    val names = listOf("Otomatik (duvar kağıdına göre)", "Beyaz", "Mint", "Şeftali", "Sarı", "Mavi")

    private val fixed = intArrayOf(
        0,
        Color.parseColor("#F2F2F2"),
        Color.parseColor("#A8F0D4"),
        Color.parseColor("#FFC9B8"),
        Color.parseColor("#FFE9A8"),
        Color.parseColor("#B9D8FF")
    )

    fun resolve(c: Context): Int {
        val i = Prefs.colorIndex(c)
        return if (i <= 0 || i >= fixed.size) Prefs.accent(c) else fixed[i]
    }
}

object Schedule {
    /** Başlangıç ve bitiş saati aynıysa gün boyu açık sayılır. */
    fun inActiveHours(c: Context): Boolean {
        val s = Prefs.startHour(c)
        val e = Prefs.endHour(c)
        if (s == e) return true
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (s < e) h in s until e else (h >= s || h < e)
    }
}
