package com.velotube.data

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class SponsorBlockSegment(
    val uuid: String,
    val startSec: Float,
    val endSec: Float,
    val category: String
) {
    val displayLabel: String
        get() = when (category) {
            "sponsor" -> "Sponsor"
            "selfpromo" -> "Self-Promo"
            "intro" -> "Intro"
            "outro" -> "Outro"
            "interaction" -> "Reminder"
            else -> "Segment"
        }

    val barColor: Color
        get() = when (category) {
            "sponsor" -> Color(0xFF22C55E)
            "selfpromo" -> Color(0xFFEAB308)
            "intro" -> Color(0xFF06B6D4)
            "outro" -> Color(0xFF3B82F6)
            "interaction" -> Color(0xFFEC4899)
            else -> Color(0xFF22C55E)
        }
}

object SponsorBlockClient {
    private const val TAG = "VeloTubeSB"
    private const val CACHE_TTL_MS = 20 * 60 * 1000L

    private data class CachedSegments(val segments: List<SponsorBlockSegment>, val timestampMs: Long)
    private val cache = ConcurrentHashMap<String, CachedSegments>()

    suspend fun fetchSegments(videoId: String): List<SponsorBlockSegment> = withContext(Dispatchers.IO) {
        if (videoId.length < 8) return@withContext emptyList()
        val now = System.currentTimeMillis()
        cache[videoId]?.let { entry ->
            if (now - entry.timestampMs < CACHE_TTL_MS) return@withContext entry.segments
        }

        val categories = URLEncoder.encode(
            """["sponsor","intro","outro","selfpromo","interaction"]""",
            "UTF-8"
        )
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=$categories"
        val result = runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "VeloTube/1.0 (Android)")
                .get()
                .build()
            NewPipeEngine.sharedOkHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val seg = obj.optJSONArray("segment") ?: continue
                        if (seg.length() < 2) continue
                        val start = seg.optDouble(0, -1.0).toFloat()
                        val end = seg.optDouble(1, -1.0).toFloat()
                        if (start >= 0f && end > start + 0.5f) {
                            add(
                                SponsorBlockSegment(
                                    uuid = obj.optString("UUID", "${videoId}_$i"),
                                    startSec = start,
                                    endSec = end,
                                    category = obj.optString("category", "sponsor")
                                )
                            )
                        }
                    }
                }.sortedBy { it.startSec }
            }
        }.onFailure {
            Log.d(TAG, "SponsorBlock lookup skipped for $videoId: ${it.message}")
        }.getOrDefault(emptyList())

        cache[videoId] = CachedSegments(result, now)
        result
    }
}
