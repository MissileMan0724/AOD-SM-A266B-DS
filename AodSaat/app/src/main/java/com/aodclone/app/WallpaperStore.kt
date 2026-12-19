package com.aodclone.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/** Seçilen duvar kağıdını uygulamanın kendi klasörüne küçültüp kaydeder (izin sorunu olmasın diye). */
object WallpaperStore {
    private fun file(c: Context) = File(c.filesDir, "wallpaper.jpg")

    fun exists(c: Context) = file(c).exists()

    fun clear(c: Context) {
        file(c).delete()
        Prefs.setAccent(c, Color.parseColor("#DDEFE8"))
    }

    fun load(c: Context): Bitmap? {
        val f = file(c)
        return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }

    fun save(c: Context, uri: Uri): Boolean {
        try {
            val bounds = BitmapFactory.Options()
            bounds.inJustDecodeBounds = true
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2600) sample *= 2

            val opts = BitmapFactory.Options()
            opts.inSampleSize = sample
            var bmp: Bitmap = c.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return false

            val rot = c.contentResolver.openInputStream(uri)?.use { exifRotation(it) } ?: 0
            if (rot != 0) {
                val m = Matrix()
                m.postRotate(rot.toFloat())
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }

            FileOutputStream(file(c)).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            Prefs.setAccent(c, accentOf(bmp))
            return true
        } catch (e: Exception) {
            return false
        }
    }

    private fun exifRotation(s: InputStream): Int {
        return try {
            when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }

    /** Duvar kağıdının ortalama rengini alıp yumuşak (pastel) bir saat rengine çevirir. */
    private fun accentOf(b: Bitmap): Int {
        val small = Bitmap.createScaledBitmap(b, 32, 32, true)
        var r = 0L
        var g = 0L
        var bl = 0L
        for (x in 0 until 32) {
            for (y in 0 until 32) {
                val p = small.getPixel(x, y)
                r += Color.red(p)
                g += Color.green(p)
                bl += Color.blue(p)
            }
        }
        val n = 32L * 32L
        val avg = Color.rgb((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
        val hsv = FloatArray(3)
        Color.colorToHSV(avg, hsv)
        hsv[1] = minOf(hsv[1] * 0.8f, 0.38f)
        hsv[2] = 0.96f
        return Color.HSVToColor(hsv)
    }
}
