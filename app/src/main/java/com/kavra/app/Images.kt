package com.kavra.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream

object Images {
    private const val MAX = 1400

    fun prepare(c: Context, uri: Uri): Pair<String, Bitmap> {
        val cr = c.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw RuntimeException("Gorsel acilamadi")

        val m = Matrix()
        val scale = MAX.toFloat() / maxOf(bmp.width, bmp.height)
        if (scale.compareTo(1f) == -1) m.postScale(scale, scale)
        val rot = rotation(c, uri)
        if (rot != 0) m.postRotate(rot.toFloat())
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        return compress(bmp)
    }

    fun prepareBitmap(bmpInput: Bitmap): Pair<String, Bitmap> {
        var bmp = bmpInput
        val scale = MAX.toFloat() / maxOf(bmp.width, bmp.height)
        if (scale.compareTo(1f) == -1) {
            bmp = Bitmap.createScaledBitmap(bmp, maxOf(1, (bmp.width * scale).toInt()), maxOf(1, (bmp.height * scale).toInt()), true)
        }
        return compress(bmp)
    }

    private fun compress(bmp: Bitmap): Pair<String, Bitmap> {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val ts = 360f / maxOf(bmp.width, bmp.height)
        val thumb = if (ts.compareTo(1f) == -1)
            Bitmap.createScaledBitmap(bmp, maxOf(1, (bmp.width * ts).toInt()), maxOf(1, (bmp.height * ts).toInt()), true)
        else bmp
        return b64 to thumb
    }

    fun preparePdf(c: Context, uri: Uri): Pair<String, String> {
        val cr = c.contentResolver
        var name = "belge.pdf"
        cr.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx) ?: name
            }
        }
        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: throw RuntimeException("PDF okunamadi")
        if (bytes.size > 15 * 1024 * 1024) throw RuntimeException("PDF 15 MB sinirini asiyor.")
        return Base64.encodeToString(bytes, Base64.NO_WRAP) to name
    }

    private fun rotation(c: Context, uri: Uri): Int {
        if (Build.VERSION.SDK_INT.compareTo(24) == -1) return 0
        return try {
            c.contentResolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (e: Exception) { 0 }
    }
}
