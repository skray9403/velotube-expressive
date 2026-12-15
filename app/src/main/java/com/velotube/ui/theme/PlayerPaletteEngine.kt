package com.velotube.ui.theme

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min

@Immutable
data class PlayerDynamicPalette(
    val accent: Color,
    val ambient: Color,
    val containerTint: Color
) {
    companion object {
        fun fromFallback(seed: Color): PlayerDynamicPalette {
            val tuned = tuneForDarkSurface(seed)
            return PlayerDynamicPalette(
                accent = tuned,
                ambient = seed,
                containerTint = tuned.copy(alpha = 0.18f)
            )
        }
    }
}

object PlayerPaletteEngine {
    private val cache = LruCache<String, PlayerDynamicPalette>(64)

    fun cachedOrNull(key: String): PlayerDynamicPalette? = cache.get(key)

    suspend fun extractForVideo(
        videoId: String,
        thumbnailUrl: String?,
        fallbackColor: Color
    ): PlayerDynamicPalette = withContext(Dispatchers.IO) {
        cache.get(videoId)?.let { return@withContext it }

        val url = thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val extracted = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
            }
            if (conn.responseCode !in 200..299) return@runCatching null
            val bytes = conn.inputStream.use { it.readBytes() }
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
            try {
                quantizeVibrantSeed(bmp)
            } finally {
                bmp.recycle()
            }
        }.getOrNull()

        val palette = if (extracted != null) {
            val tunedAccent = tuneForDarkSurface(extracted)
            PlayerDynamicPalette(
                accent = tunedAccent,
                ambient = extracted,
                containerTint = tunedAccent.copy(alpha = 0.18f)
            )
        } else {
            PlayerDynamicPalette.fromFallback(fallbackColor)
        }

        cache.put(videoId, palette)
        palette
    }

    private fun quantizeVibrantSeed(bmp: android.graphics.Bitmap): Color? {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return null

        // 12 hue buckets (30 deg each), weighted by saturation and pleasant luminance
        val bucketWeight = FloatArray(12)
        val bucketR = FloatArray(12)
        val bucketG = FloatArray(12)
        val bucketB = FloatArray(12)
        val hsv = FloatArray(3)

        val stepX = max(1, w / 28)
        val stepY = max(1, h / 18)
        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val px = bmp.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val s = hsv[1]
                val v = hsv[2]
                if (s < 0.22f || v < 0.18f || v > 0.96f) continue
                val bucket = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                val weight = s * s * (1f - kotlin.math.abs(v - 0.58f))
                bucketWeight[bucket] += weight
                bucketR[bucket] += r * weight
                bucketG[bucket] += g * weight
                bucketB[bucket] += b * weight
            }
        }

        var bestIdx = -1
        var bestW = 0.15f
        for (i in 0 until 12) {
            if (bucketWeight[i] > bestW) {
                bestW = bucketWeight[i]
                bestIdx = i
            }
        }
        if (bestIdx == -1) return null

        val r = (bucketR[bestIdx] / bestW).toInt().coerceIn(0, 255)
        val g = (bucketG[bestIdx] / bestW).toInt().coerceIn(0, 255)
        val b = (bucketB[bestIdx] / bestW).toInt().coerceIn(0, 255)
        return Color(r, g, b)
    }
}

private fun tuneForDarkSurface(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    // Ensure crisp Material 3 Expressive contrast on dark/AMOLED surfaces
    hsv[1] = hsv[1].coerceIn(0.48f, 0.82f)
    hsv[2] = max(hsv[2], 0.84f).coerceAtMost(0.98f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
