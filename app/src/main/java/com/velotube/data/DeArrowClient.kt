package com.velotube.data

import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

data class DeArrowResult(
    val title: String? = null,
    val thumbnailUrl: String? = null
)

object DeArrowClient {
    private const val TAG = "DeArrowClient"
    private const val MAX_RESPONSE_BYTES = 1024 * 1024
    private val cache = LruCache<String, DeArrowResult>(256)

    suspend fun fetchBranding(videoId: String): DeArrowResult? = withContext(Dispatchers.IO) {
        if (!SecurityGuards.isValidVideoId(videoId)) return@withContext null
        cache.get(videoId)?.let { return@withContext it }

        runCatching {
            val hashPrefix = SecurityGuards.sha256HexPrefix(videoId, 4)
            val req = Request.Builder()
                .url("https://sponsor.ajay.app/api/branding/$hashPrefix")
                .header("User-Agent", "VeloTube/1.0 (Android)")
                .get()
                .build()
            NewPipeEngine.sharedOkHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val empty = DeArrowResult()
                    cache.put(videoId, empty)
                    return@use empty
                }
                val raw = resp.body?.byteStream()?.use {
                    SecurityGuards.readBoundedText(it, MAX_RESPONSE_BYTES)
                }.orEmpty()
                if (raw.isBlank()) {
                    val empty = DeArrowResult()
                    cache.put(videoId, empty)
                    return@use empty
                }
                val bucket = JSONObject(raw)
                val root = bucket.optJSONObject(videoId)
                if (root == null) {
                    val empty = DeArrowResult()
                    cache.put(videoId, empty)
                    return@use empty
                }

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
            }
        }.onFailure {
            Log.w(TAG, "DeArrow lookup skipped")
        }.getOrNull()
    }
}
