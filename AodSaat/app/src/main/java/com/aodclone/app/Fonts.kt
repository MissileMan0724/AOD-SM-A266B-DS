package com.aodclone.app

import android.content.Context
import android.graphics.Typeface

object Fonts {
    @Volatile
    private var cached: Typeface? = null

    /** Yuvarlak köşeli kalın saat fontu (Nunito, değişken ağırlık). Bulunamazsa sistem fontu. */
    fun clock(c: Context): Typeface {
        cached?.let { return it }
        val built: Typeface? = try {
            Typeface.Builder(c.applicationContext.assets, "fonts/nunito.ttf")
                .setFontVariationSettings("'wght' 900")
                .build()
        } catch (e: Exception) {
            null
        }
        val tf = built ?: Typeface.create("sans-serif-black", Typeface.NORMAL)
        cached = tf
        return tf
    }
}
