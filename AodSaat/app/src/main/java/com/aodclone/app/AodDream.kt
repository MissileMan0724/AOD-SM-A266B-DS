package com.aodclone.app

import android.service.dreams.DreamService

/** Ekran koruyucu modu: Ayarlar > Ekran > Ekran koruyucu'dan seçilir, şarjdayken çalışır. */
class AodDream : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false
        setContentView(AodView(this))
    }
}
