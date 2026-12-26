package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses Photo Picker images into compact JPEG data URIs (<= 90KB Base64)
 * so product photos sync directly across Admin & Customer screens without requiring
 * storage permissions or Firebase Storage.
 */
object ImageUtils {
    private const val MAX_DIM_PX = 380
    private const val JPEG_QUALITY = 62
    private const val MAX_BASE64_LEN = 135_000

    fun compressUriToDataUrl(context: Context, uri: Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > MAX_DIM_PX * 2 ||
                (bounds.outHeight / sampleSize) > MAX_DIM_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val scale = max(raw.width, raw.height).toFloat() / MAX_DIM_PX.toFloat()
            val scaled = if (scale > 1f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width / scale).toInt().coerceAtLeast(1),
                    (raw.height / scale).toInt().coerceAtLeast(1),
                    true
                )
            } else raw

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            var bytes = out.toByteArray()
            var encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > MAX_BASE64_LEN) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, 40, out)
                bytes = out.toByteArray()
                encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
            if (scaled !== raw) raw.recycle()
            if (encoded.length > MAX_BASE64_LEN) null else "data:image/jpeg;base64,$encoded"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUrlToBitmap(dataUrl: String): Bitmap? {
        return try {
            if (!dataUrl.startsWith("data:image")) return null
            val base64Part = dataUrl.substringAfter("base64,", "")
            if (base64Part.isBlank()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
