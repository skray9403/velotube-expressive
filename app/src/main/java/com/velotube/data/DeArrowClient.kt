package com.velotube.data

import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class DeArrowResult(
    val title: String? = null,
    val thumbnailUrl: String? = null
)

object DeArrowClient {
    private const val TAG = "DeArrowClient"
    private val cache = LruCache<String, DeArrowResult>(256)

    suspend fun fetchBranding(videoId: String): DeArrowResult? = withContext(Dispatchers.IO) {
        if (videoId.length != 11) return@withContext null
        cache.get(videoId)?.let { return@withContext it }

        runCatching {
            val conn = (URL("https://sponsor.ajay.app/api/branding?videoID=$videoId")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("User-Agent", "VeloTube/1.0 (Android)")
            }
            if (conn.responseCode !in 200..299) {
                val empty = DeArrowResult()
                cache.put(videoId, empty)
                return@runCatching empty
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(raw)

            var bestTitle: String? = null
            val titles = root.optJSONArray("titles")
            if (titles != null) {
                for (i in 0 until titles.length()) {
                    val t = titles.optJSONObject(i) ?: continue
                    val votes = t.optInt("votes", 0)
                    val locked = t.optBoolean("locked", false)
                    val candidate = t.optString("title").takeIf { it.isNotBlank() }
                    if (candidate != null && (votes >= 0 || locked)) {
                        bestTitle = candidate.replace(">", "").trim()
                        break
                    }
                }
            }

            var bestThumb: String? = null
            val thumbs = root.optJSONArray("thumbnails")
            if (thumbs != null) {
                for (i in 0 until thumbs.length()) {
                    val th = thumbs.optJSONObject(i) ?: continue
                    val original = th.optBoolean("original", false)
                    val votes = th.optInt("votes", 0)
                    val locked = th.optBoolean("locked", false)
                    if (!original && (votes >= 0 || locked) && th.has("timestamp")) {
                        val ts = th.optDouble("timestamp", -1.0)
                        if (ts >= 0.0) {
                            bestThumb = "https://dearrow-thumb.ajay.app/api/v1/getThumbnail?videoID=$videoId&time=$ts"
                            break
                        }
                    }
                }
            }

            DeArrowResult(title = bestTitle, thumbnailUrl = bestThumb).also {
                cache.put(videoId, it)
            }
        }.onFailure {
            Log.w(TAG, "DeArrow lookup skipped for $videoId: ${it.message}")
        }.getOrNull()
    }
}
