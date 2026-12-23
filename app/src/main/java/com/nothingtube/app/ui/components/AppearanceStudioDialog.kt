package com.nothingtube.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

fun saveDownscaledWallpaper(context: Context, uri: Uri): File? {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 1440) { sample *= 2 }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        context.filesDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("custom_wallpaper_") && f.name.endsWith(".jpg")) f.delete()
        }
        val out = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
        FileOutputStream(out).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        bmp.recycle()
        out
    } catch (_: Throwable) {
        null
    }
}
