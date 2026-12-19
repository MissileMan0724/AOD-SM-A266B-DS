package com.aodclone.app

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val reqPick = 1
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "AOD Saat"

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(12), dp(20), dp(40))

        text(
            root,
            "Siyah zeminde saat, tarih, pil ve bildirim ikonlarını gösterir. " +
                "Önce aşağıdaki izinleri ver, sonra \"Şimdi dene\" ile bak."
        )

        statusView = TextView(this)
        statusView.setPadding(0, dp(10), 0, dp(4))
        root.addView(statusView)

        button(root, "Şimdi dene") {
            startActivity(Intent(this, AodActivity::class.java))
        }

        heading(root, "İzinler")
        button(root, "Bildirim erişimi (ikonlar için)") {
            open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        button(root, "Üstte gösterme izni (otomatik başlatma için)") {
            open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        button(root, "Pil kısıtlamasını kaldır") {
            open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        button(root, "Tam ekran bildirim izni") {
            if (Build.VERSION.SDK_INT >= 34) {
                open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
            } else {
                toast("Bu Android sürümünde gerek yok")
            }
        }
        button(root, "Uygulama bilgisi (Kısıtlı ayarlara izin ver)") {
            open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }

        heading(root, "Görünüm")
        sliderRow(root, "Saat boyutu", 70, 130, Prefs.clockSize(this), "%") { Prefs.setClockSize(this, it) }
        spinnerRow(root, "Saat rengi", Themes.names, Prefs.colorIndex(this)) { Prefs.setColorIndex(this, it) }
        sliderRow(root, "Parlaklık", 1, 40, Prefs.brightness(this), "%") { Prefs.setBrightness(this, it) }
        switchRow(root, "Bildirim ikonlarını göster", Prefs.showIcons(this)) { Prefs.setShowIcons(this, it) }

        heading(root, "Duvar kağıdı")
        button(root, "Duvar kağıdı seç") { pickWallpaper() }
        button(root, "Duvar kağıdını kaldır") {
            WallpaperStore.clear(this)
            toast("Kaldırıldı")
        }
        sliderRow(root, "Duvar kağıdı görünürlüğü", 0, 50, Prefs.wallpaperAlpha(this), "%") {
            Prefs.setWallpaperAlpha(this, it)
        }

        heading(root, "Otomatik başlatma (deneysel)")
        switchRow(root, "Ekran kapanınca AOD'yi aç", Prefs.autoStart(this)) { on ->
            Prefs.setAutoStart(this, on)
            if (on) {
                askNotificationPermission()
                AodService.start(this)
            } else {
                AodService.stop(this)
            }
        }
        switchRow(root, "Sadece şarjdayken", Prefs.chargingOnly(this)) { Prefs.setChargingOnly(this, it) }
        val hours = (0..23).map { "%02d:00".format(it) }
        spinnerRow(root, "Başlangıç saati", hours, Prefs.startHour(this)) { Prefs.setStartHour(this, it) }
        spinnerRow(root, "Bitiş saati (aynıysa gün boyu açık)", hours, Prefs.endHour(this)) {
            Prefs.setEndHour(this, it)
        }

        heading(root, "Diğer yollar")
        text(
            root,
            "Hızlı ayarlar panelinde kalem simgesine dokunup \"AOD\" karosunu ekleyebilirsin. " +
                "Şarjdayken otomatik için Ekran koruyucu olarak da seçebilirsin."
        )
        button(root, "Ekran koruyucu ayarlarını aç") { open(Intent(Settings.ACTION_DREAM_SETTINGS)) }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        if (Prefs.autoStart(this)) AodService.start(this)
    }

    override fun onResume() {
        super.onResume()
        val nm = getSystemService(NotificationManager::class.java)!!
        val listener = nm.isNotificationListenerAccessGranted(ComponentName(this, NotifService::class.java))
        val overlay = Settings.canDrawOverlays(this)
        val battery = getSystemService(PowerManager::class.java)!!.isIgnoringBatteryOptimizations(packageName)
        statusView.text = "Bildirim erişimi: ${onOff(listener)}\n" +
            "Üstte gösterme: ${onOff(overlay)}\n" +
            "Pil kısıtlaması kaldırıldı: ${onOff(battery)}"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqPick && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            if (WallpaperStore.save(this, uri)) toast("Duvar kağıdı kaydedildi") else toast("Resim okunamadı")
        }
    }

    // ---- yardımcılar ----

    private fun onOff(b: Boolean) = if (b) "Açık" else "Kapalı"

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun open(i: Intent) {
        try {
            startActivity(i)
        } catch (e: Exception) {
            toast("Bu ekran açılamadı")
        }
    }

    private fun pickWallpaper() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "image/*"
        @Suppress("DEPRECATION")
        startActivityForResult(i, reqPick)
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    private fun heading(parent: LinearLayout, s: String) {
        val t = TextView(this)
        t.text = s
        t.textSize = 18f
        t.setTypeface(null, android.graphics.Typeface.BOLD)
        t.setPadding(0, dp(22), 0, dp(6))
        parent.addView(t)
    }

    private fun text(parent: LinearLayout, s: String) {
        val t = TextView(this)
        t.text = s
        t.setPadding(0, dp(4), 0, dp(4))
        parent.addView(t)
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit) {
        val b = Button(this)
        b.text = label
        b.isAllCaps = false
        b.setOnClickListener { action() }
        parent.addView(b)
    }

    private fun switchRow(parent: LinearLayout, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val s = Switch(this)
        s.text = label
        s.isChecked = checked
        s.setPadding(0, dp(8), 0, dp(8))
        s.setOnCheckedChangeListener { _, b -> onChange(b) }
        parent.addView(s)
    }

    private fun sliderRow(
        parent: LinearLayout, label: String, lo: Int, hi: Int, value: Int, unit: String, onChange: (Int) -> Unit
    ) {
        val t = TextView(this)
        t.text = "$label: $value$unit"
        t.setPadding(0, dp(10), 0, 0)
        val sb = SeekBar(this)
        sb.max = hi - lo
        sb.progress = value - lo
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val v = progress + lo
                t.text = "$label: $v$unit"
                if (fromUser) onChange(v)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        parent.addView(t)
        parent.addView(sb)
    }

    private fun spinnerRow(
        parent: LinearLayout, label: String, items: List<String>, selected: Int, onSelect: (Int) -> Unit
    ) {
        val t = TextView(this)
        t.text = label
        t.setPadding(0, dp(10), 0, 0)
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        sp.setSelection(selected)
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                onSelect(pos)
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        parent.addView(t)
        parent.addView(sp)
    }
}
