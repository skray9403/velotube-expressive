package com.velotube.data

import android.graphics.BitmapFactory
import android.util.LruCache
import android.util.Xml
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.velotube.model.Channel
import com.velotube.model.Playlist
import com.velotube.model.SponsorSegment
import com.velotube.model.Video
import com.velotube.model.VideoComment
import com.velotube.model.formatCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

data class VideoEnrichment(
    val likes: Int? = null,
    val dislikes: Int? = null,
    val sponsorSegment: SponsorSegment? = null
)

object ThumbnailCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(url: String): ImageBitmap? = cache.get(url)

    suspend fun load(url: String): ImageBitmap? {
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
                }
                try {
                    if (conn.responseCode != 200) return@runCatching null
                    val bytes = conn.inputStream.use { it.readBytes() }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 640, 360)
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()?.also {
                        cache.put(url, it)
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }

    private fun calculateInSampleSize(w: Int, h: Int, reqW: Int, reqH: Int): Int {
        var inSample = 1
        while (w / (inSample * 2) >= reqW && h / (inSample * 2) >= reqH) {
            inSample *= 2
        }
        return inSample
    }
}


data class ResolvedStream(
    val videoId: String,
    val videoUrl: String,
    val audioUrl: String?,
    val qualityLabel: String,
    val durationSec: Int,
    val userAgent: String
)


data class AuthenticatedAccountSync(
    val homeVideos: List<Video> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val historyVideoIds: List<String> = emptyList()
)

object YouTubeBackend {

    private val palettePool = listOf(
        Pair(listOf(Color(0xFF28314E), Color(0xFF141927), Color(0xFF3B2846)), Color(0xFF6378FF)),
        Pair(listOf(Color(0xFF12364C), Color(0xFF0E1726), Color(0xFF2E1A3B)), Color(0xFF38BDF8)),
        Pair(listOf(Color(0xFF473118), Color(0xFF1C1714), Color(0xFF2C231D)), Color(0xFFF59E0B)),
        Pair(listOf(Color(0xFF153E36), Color(0xFF0E1D24), Color(0xFF1E2B44)), Color(0xFF34D399))
    )

    suspend fun fetchSubscriptionsFeed(channels: List<Channel>): List<Video> = withContext(Dispatchers.IO) {
        coroutineScope {
            channels.map { channel ->
                async {
                    runCatching { fetchChannelRss(channel) }.getOrDefault(emptyList())
                }
            }.awaitAll()
                .flatten()
                .distinctBy { it.id }
                .take(60)
        }
    }

    private fun fetchChannelRss(channel: Channel): List<Video> {
        val url = "https://www.youtube.com/feeds/videos.xml?channel_id=${channel.id}"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
        }
        return try {
            if (conn.responseCode != 200) return emptyList()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(conn.inputStream, "UTF-8")

            val results = mutableListOf<Video>()
            var inEntry = false
            var videoId = ""
            var title = ""
            var published = ""
            var thumbnail = ""
            var views = 0
            var likes = 0
            var isShort = false

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && results.size < 12) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name
                        when {
                            tag == "entry" -> {
                                inEntry = true
                                videoId = ""; title = ""; published = ""; thumbnail = ""
                                views = 0; likes = 0; isShort = false
                            }
                            inEntry && tag == "yt:videoId" -> videoId = parser.nextText().trim()
                            inEntry && tag == "title" -> title = parser.nextText().trim()
                            inEntry && tag == "published" -> published = parser.nextText().trim()
                            inEntry && tag == "link" -> {
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                if (href.contains("/shorts/")) isShort = true
                            }
                            inEntry && tag == "media:thumbnail" -> {
                                thumbnail = parser.getAttributeValue(null, "url").orEmpty()
                            }
                            inEntry && tag == "media:statistics" -> {
                                views = parser.getAttributeValue(null, "views")?.toIntOrNull() ?: 0
                            }
                            inEntry && tag == "media:starRating" -> {
                                likes = parser.getAttributeValue(null, "count")?.toIntOrNull() ?: 0
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "entry" && inEntry) {
                            inEntry = false
                            if (videoId.isNotEmpty() && title.isNotEmpty() && !isShort && !title.contains("#short", ignoreCase = true)) {
                                val (grad, glow) = palettePool[abs(videoId.hashCode()) % palettePool.size]
                                val ageInfo = formatRelativeAge(published)
                                results += Video(
                                    id = videoId,
                                    channelId = channel.id,
                                    title = title,
                                    durationSec = 14 * 60 + (abs(videoId.hashCode()) % 600),
                                    initialProgress = 0f,
                                    viewsLabel = if (views > 0) "${formatCount(views)} views" else "YouTube",
                                    ageLabel = ageInfo.first,
                                    isToday = ageInfo.second,
                                    is4kHdr = true,
                                    isLongForm = true,
                                    tag = "HD",
                                    qualityBadge = "YouTube HD",
                                    likesCount = likes,
                                    dislikesCount = (likes / 45).coerceAtLeast(1),
                                    captionLine = "",
                                    artworkGradient = grad,
                                    ambientGlow = glow,
                                    thumbnailUrl = thumbnail.ifEmpty { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
                                    isRealYouTube = true
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
            results
        } finally {
            conn.disconnect()
        }
    }

    suspend fun searchYouTube(query: String): Pair<List<Video>, List<Channel>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList<Video>() to emptyList()
        runCatching {
            val payload = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20250101.00.00")
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
                put("query", trimmed)
            }.toString()

            val conn = (URL("https://www.youtube.com/youtubei/v1/search").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@runCatching emptyList<Video>() to emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                parseInnerTubeSearch(JSONObject(body))
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList<Video>() to emptyList())
    }

    private fun parseInnerTubeSearch(root: JSONObject): Pair<List<Video>, List<Channel>> {
        val videos = mutableListOf<Video>()
        val channels = linkedMapOf<String, Channel>()

        fun walk(node: Any?) {
            if (videos.size >= 16) return
            when (node) {
                is JSONObject -> {
                    if (node.has("videoRenderer")) {
                        val vr = node.optJSONObject("videoRenderer")
                        if (vr != null) {
                            val vid = vr.optString("videoId")
                            val title = extractRunsText(vr.optJSONObject("title"))
                            val chName = extractRunsText(vr.optJSONObject("ownerText"))
                                .ifBlank { extractRunsText(vr.optJSONObject("longBylineText")) }
                                .ifBlank { "YouTube" }
                            val chId = extractChannelId(vr.optJSONObject("ownerText"))
                                .ifBlank { "yt_${abs(chName.hashCode())}" }
                            val lengthText = vr.optJSONObject("lengthText")?.optString("simpleText").orEmpty()
                            val durationSec = parseDurationSeconds(lengthText)
                            val viewsText = vr.optJSONObject("shortViewCountText")?.optString("simpleText")
                                ?: vr.optJSONObject("viewCountText")?.optString("simpleText")
                                ?: "YouTube"
                            val ageText = vr.optJSONObject("publishedTimeText")?.optString("simpleText").orEmpty()
                                .ifBlank { "Recent" }

                            if (vid.length == 11 && title.isNotBlank() && durationSec > 0) {
                                val (grad, glow) = palettePool[abs(vid.hashCode()) % palettePool.size]
                                if (chId !in channels) {
                                    channels[chId] = Channel(
                                        id = chId,
                                        name = chName,
                                        handle = "@${chName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                                        initials = chName.split(" ").filter { it.isNotBlank() }
                                            .take(2).joinToString("") { it.first().uppercase() }
                                            .ifBlank { "YT" },
                                        subscriberCount = "YouTube Channel",
                                        accentColor = glow,
                                        avatarUrl = vr.optJSONObject("channelThumbnailSupportedRenderers")
                                            ?.optJSONObject("channelThumbnailWithLinkRenderer")
                                            ?.optJSONObject("thumbnail")
                                            ?.optJSONArray("thumbnails")
                                            ?.optJSONObject(0)
                                            ?.optString("url")
                                            ?.takeIf { it.isNotBlank() }
                                    )
                                }
                                videos += Video(
                                    id = vid,
                                    channelId = chId,
                                    title = title,
                                    durationSec = durationSec,
                                    initialProgress = 0f,
                                    viewsLabel = viewsText,
                                    ageLabel = ageText,
                                    isToday = ageText.contains("hour") || ageText.contains("minute"),
                                    is4kHdr = true,
                                    isLongForm = durationSec >= 20 * 60,
                                    tag = if (lengthText.isNotBlank()) lengthText else "HD",
                                    qualityBadge = "YouTube HD",
                                    likesCount = 0,
                                    dislikesCount = 0,
                                    captionLine = "",
                                    artworkGradient = grad,
                                    ambientGlow = glow,
                                    thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                                    isRealYouTube = true
                                )
                            }
                        }
                    } else {
                        val keys = node.keys()
                        while (keys.hasNext()) {
                            walk(node.opt(keys.next()))
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        walk(node.opt(i))
                    }
                }
            }
        }

        walk(root)
        return videos.distinctBy { it.id } to channels.values.toList()
    }

    suspend fun fetchEnrichment(
        videoId: String,
        durationSec: Int,
        fetchDislikes: Boolean,
        fetchSponsor: Boolean
    ): VideoEnrichment = withContext(Dispatchers.IO) {
        coroutineScope {
            val rydDeferred = if (fetchDislikes && SecurityGuards.isValidVideoId(videoId)) {
                async {
                    runCatching {
                        val conn = (URL("https://returnyoutubedislikeapi.com/votes?videoId=$videoId").openConnection() as HttpURLConnection).apply {
                            connectTimeout = 5_000
                            readTimeout = 5_000
                        }
                        try {
                            if (conn.responseCode != 200) return@runCatching null
                            val raw = conn.inputStream.use { SecurityGuards.readBoundedText(it, 256 * 1024) }
                            val json = JSONObject(raw)
                            Pair(json.optInt("likes", -1), json.optInt("dislikes", -1))
                        } finally {
                            conn.disconnect()
                        }
                    }.getOrNull()
                }
            } else null

            // SponsorBlock is handled with k-anonymity SHA-256 hash-prefix lookup in SponsorBlockClient
            val sbDeferred: kotlinx.coroutines.Deferred<SponsorSegment?>? = null

            val ryd = rydDeferred?.await()
            val sb = sbDeferred?.await()
            VideoEnrichment(
                likes = ryd?.first?.takeIf { it >= 0 },
                dislikes = ryd?.second?.takeIf { it >= 0 },
                sponsorSegment = sb
            )
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractChannelId(ownerText: JSONObject?): String {
        val runs = ownerText?.optJSONArray("runs") ?: return ""
        return runs.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            .orEmpty()
    }

    private fun parseDurationSeconds(text: String): Int {
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun formatRelativeAge(iso: String): Pair<String, Boolean> {
        return runCatching {
            val instant = Instant.parse(iso)
            val hours = Duration.between(instant, Instant.now()).toHours().coerceAtLeast(0)
            when {
                hours < 1 -> "Just now" to true
                hours < 24 -> "${hours}h ago" to true
                hours < 24 * 7 -> "${hours / 24}d ago" to false
                else -> "${hours / (24 * 7)}w ago" to false
            }
        }.getOrDefault("Recent" to false)
    }

    suspend fun fetchComments(videoId: String): List<VideoComment> = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", "2.20250101.00.00")
                    put("hl", "en")
                    put("gl", "US")
                })
            }
            val firstBody = JSONObject().apply {
                put("context", ctx)
                put("videoId", videoId)
            }.toString()
            val firstJson = postInnerTube("https://www.youtube.com/youtubei/v1/next", firstBody)
                ?: return@runCatching emptyList()

            val token = findCommentsContinuationToken(firstJson) ?: return@runCatching emptyList()
            val nextBody = JSONObject().apply {
                put("context", ctx)
                put("continuation", token)
            }.toString()
            val nextJson = postInnerTube("https://www.youtube.com/youtubei/v1/next", nextBody)
                ?: return@runCatching emptyList()

            val results = mutableListOf<VideoComment>()
            fun walk(node: Any?) {
                if (results.size >= 25) return
                when (node) {
                    is JSONObject -> {
                        if (node.has("commentEntityPayload")) {
                            val p = node.optJSONObject("commentEntityPayload")
                            val author = p?.optJSONObject("author")?.optString("displayName").orEmpty()
                            val props = p?.optJSONObject("properties")
                            val text = props?.optJSONObject("content")?.optString("content").orEmpty()
                            val age = props?.optString("publishedTime").orEmpty().ifBlank { "Recent" }
                            val cid = props?.optString("commentId").orEmpty().ifBlank { "c_${results.size}" }
                            if (author.isNotBlank() && text.isNotBlank()) {
                                results += VideoComment(id = cid, author = author, age = age, text = text)
                            }
                        } else {
                            val keys = node.keys()
                            while (keys.hasNext()) walk(node.opt(keys.next()))
                        }
                    }
                    is JSONArray -> {
                        for (i in 0 until node.length()) walk(node.opt(i))
                    }
                }
            }
            walk(nextJson)
            results
        }.getOrDefault(emptyList())
    }

    private fun postInnerTube(url: String, payload: String): JSONObject? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
        }
        return try {
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) null
            else JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private fun findCommentsContinuationToken(root: JSONObject): String? {
        fun walk(node: Any?, inCommentsSection: Boolean): String? {
            when (node) {
                is JSONObject -> {
                    val isComments = inCommentsSection ||
                        node.optString("sectionIdentifier") == "comment-item-section"
                    if (isComments && node.has("continuationCommand")) {
                        val cmd = node.optJSONObject("continuationCommand")
                        val tok = cmd?.optString("token").orEmpty()
                        if (tok.isNotBlank()) return tok
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) {
                        val found = walk(node.opt(keys.next()), isComments)
                        if (found != null) return found
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        val found = walk(node.opt(i), inCommentsSection)
                        if (found != null) return found
                    }
                }
            }
            return null
        }
        return walk(root, false)
    }


    private const val IOS_USER_AGENT =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"

    suspend fun resolveStream(videoId: String): ResolvedStream? = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "IOS")
                        put("clientVersion", "20.10.4")
                        put("deviceMake", "Apple")
                        put("deviceModel", "iPhone16,2")
                        put("osName", "iPhone")
                        put("osVersion", "18.3.2.22D82")
                        put("hl", "en")
                        put("gl", "US")
                        put("userAgent", IOS_USER_AGENT)
                    })
                })
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
            }
            val conn = (URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 10000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", IOS_USER_AGENT)
            }
            val body = try {
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val root = JSONObject(body)
            val status = root.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
            if (status != "OK") return@withContext null

            val durationSec = root.optJSONObject("videoDetails")
                ?.optString("lengthSeconds")
                ?.toIntOrNull()
                ?: 0

            val sd = root.optJSONObject("streamingData") ?: return@withContext null
            val adaptive = sd.optJSONArray("adaptiveFormats")
            val muxed = sd.optJSONArray("formats")

            var bestVideoUrl: String? = null
            var bestVideoScore = -1
            var bestQuality = "HD"

            var bestAudioUrl: String? = null
            var bestAudioBitrate = -1

            if (adaptive != null) {
                for (i in 0 until adaptive.length()) {
                    val f = adaptive.optJSONObject(i) ?: continue
                    val streamUrl = f.optString("url").orEmpty()
                    if (streamUrl.isBlank()) continue
                    val mime = f.optString("mimeType").orEmpty()
                    val height = f.optInt("height", 0)
                    val bitrate = f.optInt("bitrate", 0)
                    val qLabel = f.optString("qualityLabel").orEmpty()

                    if (mime.startsWith("video/mp4") && height > 0) {
                        // Prefer H.264 (avc1) up to 1080p for instant hardware decode on all Android devices
                        val isAvc = mime.contains("avc1")
                        val cappedHeight = if (height <= 1080) height else 0
                        val score = (if (isAvc) 10_000 else 0) + cappedHeight
                        if (score > bestVideoScore) {
                            bestVideoScore = score
                            bestVideoUrl = streamUrl
                            bestQuality = qLabel.ifBlank { "${height}p" }
                        }
                    } else if (mime.startsWith("audio/mp4")) {
                        if (bitrate > bestAudioBitrate) {
                            bestAudioBitrate = bitrate
                            bestAudioUrl = streamUrl
                        }
                    }
                }
            }

            // Fallback to muxed progressive MP4 if adaptive missing
            if (bestVideoUrl == null && muxed != null) {
                for (i in 0 until muxed.length()) {
                    val f = muxed.optJSONObject(i) ?: continue
                    val streamUrl = f.optString("url").orEmpty()
                    if (streamUrl.isNotBlank()) {
                        bestVideoUrl = streamUrl
                        bestAudioUrl = null
                        bestQuality = f.optString("qualityLabel").ifBlank { "HD" }
                        break
                    }
                }
            }

            val finalVideo = bestVideoUrl ?: return@withContext null
            ResolvedStream(
                videoId = videoId,
                videoUrl = finalVideo,
                audioUrl = bestAudioUrl,
                qualityLabel = bestQuality,
                durationSec = durationSec,
                userAgent = IOS_USER_AGENT
            )
        } catch (_: Exception) {
            null
        }
    }


    suspend fun fetchAuthenticatedAccountSync(
        cookies: String,
        authHeader: String
    ): AuthenticatedAccountSync = withContext(Dispatchers.IO) {
        val homeVideos = mutableListOf<Video>()
        val channelsById = linkedMapOf<String, Channel>()
        val playlistsById = linkedMapOf<String, Playlist>()
        val historyIds = mutableListOf<String>()

        fun postAuthBrowse(browseId: String): JSONObject? {
            return try {
                val conn = (URL("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 9000
                    readTimeout = 9000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36")
                    setRequestProperty("Cookie", cookies)
                    setRequestProperty("Authorization", authHeader)
                    setRequestProperty("Origin", "https://www.youtube.com")
                    setRequestProperty("X-Origin", "https://www.youtube.com")
                }
                val payload = JSONObject().apply {
                    put("browseId", browseId)
                    put("context", JSONObject().apply {
                        put("client", JSONObject().apply {
                            put("clientName", "WEB")
                            put("clientVersion", "2.20250312.00.00")
                            put("hl", "en")
                            put("gl", "US")
                        })
                    })
                }.toString()
                try {
                    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) return null
                    val raw = conn.inputStream.use { SecurityGuards.readBoundedText(it, 6 * 1024 * 1024) }
                    JSONObject(raw)
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                null
            }
        }

        val palette = listOf(
            Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047),
            Color(0xFFFB8C00), Color(0xFF8E24AA), Color(0xFF00ACC1)
        )

        fun appendVideoNode(
            vid: String,
            title: String,
            chNameRaw: String,
            chIdRaw: String,
            avatar: String?,
            viewsRaw: String,
            ageRaw: String,
            durationText: String,
            targetList: MutableList<Video>
        ) {
            if (vid.length != 11 || title.isBlank() || targetList.any { it.id == vid }) return
            // Strict Shorts filter: skip #shorts titles and <= 60s vertical clips
            if (title.contains("#short", ignoreCase = true)) return
            val parsedDur = parseDurationSeconds(durationText)
            if (parsedDur in 1..60) return
            val chName = chNameRaw.ifBlank { "YouTube" }
            val chId = chIdRaw.ifBlank { "yt_${chName.lowercase().replace(Regex("[^a-z0-9]"), "")}" }
            if (!channelsById.containsKey(chId)) {
                val initials = chName.split(" ").filter { it.isNotBlank() }
                    .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "YT" }
                channelsById[chId] = Channel(
                    id = chId,
                    name = chName,
                    handle = "@${chName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                    initials = initials,
                    subscriberCount = "YouTube",
                    accentColor = palette[kotlin.math.abs(chId.hashCode()) % palette.size],
                    avatarUrl = avatar
                )
            }
            val views = viewsRaw.ifBlank { "Recommended" }
            val age = ageRaw.ifBlank { "Recent" }
            val dur = parsedDur
            val thumb = "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            val accent = palette[kotlin.math.abs(chId.hashCode()) % palette.size]
            val is4k = title.contains("4K", true) || title.contains("HDR", true)
            targetList += Video(
                id = vid,
                channelId = chId,
                title = title,
                durationSec = dur,
                initialProgress = 0f,
                viewsLabel = views,
                ageLabel = age,
                isToday = age.contains("hour", true) || age.contains("min", true),
                is4kHdr = is4k,
                isLongForm = dur >= 1200,
                tag = if (is4k) "4K HDR" else "HD",
                qualityBadge = if (is4k) "4K HDR" else "YouTube HD",
                likesCount = 0,
                dislikesCount = 0,
                captionLine = "",
                artworkGradient = listOf(accent, Color(0xFF121216)),
                ambientGlow = accent,
                thumbnailUrl = thumb,
                isRealYouTube = true
            )
        }

        fun collectVideos(node: Any?, targetList: MutableList<Video>, maxItems: Int) {
            if (targetList.size >= maxItems) return
            when (node) {
                is JSONObject -> {
                    if (node.has("reelShelfRenderer") || node.has("reelItemRenderer") || node.has("shortsLockupViewModel")) {
                        return
                    }
                    val vr = node.optJSONObject("videoRenderer")
                        ?: node.optJSONObject("gridVideoRenderer")
                        ?: node.optJSONObject("compactVideoRenderer")
                    if (vr != null) {
                        val vid = vr.optString("videoId")
                        val title = extractRunsText(vr.optJSONObject("title"))
                        val chName = extractRunsText(vr.optJSONObject("ownerText"))
                            .ifBlank { extractRunsText(vr.optJSONObject("longBylineText")) }
                            .ifBlank { extractRunsText(vr.optJSONObject("shortBylineText")) }
                        val chId = extractChannelId(vr.optJSONObject("ownerText"))
                            .ifBlank { extractChannelId(vr.optJSONObject("longBylineText")) }
                            .ifBlank { extractChannelId(vr.optJSONObject("shortBylineText")) }
                        val avatar = vr.optJSONObject("channelThumbnailSupportedRenderers")
                            ?.optJSONObject("channelThumbnailWithLinkRenderer")
                            ?.optJSONObject("thumbnail")
                            ?.optJSONArray("thumbnails")
                            ?.optJSONObject(0)?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                        val views = extractRunsText(vr.optJSONObject("shortViewCountText"))
                            .ifBlank { extractRunsText(vr.optJSONObject("viewCountText")) }
                        val age = extractRunsText(vr.optJSONObject("publishedTimeText"))
                        val durText = extractRunsText(vr.optJSONObject("lengthText"))
                        appendVideoNode(vid, title, chName, chId, avatar, views, age, durText, targetList)
                    }

                    val lockup = node.optJSONObject("lockupViewModel")
                    if (lockup != null && !lockup.optString("contentType").contains("PLAYLIST", true)) {
                        val vid = lockup.optString("contentId")
                        if (vid.length == 11) {
                            val metaVm = lockup.optJSONObject("metadata")
                                ?.optJSONObject("lockupMetadataViewModel")
                            val title = metaVm?.optJSONObject("title")?.optString("content").orEmpty()
                            val metaRows = metaVm?.optJSONObject("metadata")
                                ?.optJSONObject("contentMetadataViewModel")
                                ?.optJSONArray("metadataRows")
                            val parts = mutableListOf<String>()
                            if (metaRows != null) {
                                for (r in 0 until metaRows.length()) {
                                    val rowParts = metaRows.optJSONObject(r)?.optJSONArray("metadataParts") ?: continue
                                    for (p in 0 until rowParts.length()) {
                                        val txt = rowParts.optJSONObject(p)?.optJSONObject("text")?.optString("content").orEmpty().trim()
                                        if (txt.isNotBlank()) parts += txt
                                    }
                                }
                            }
                            val chName = parts.firstOrNull().orEmpty()
                            val views = parts.firstOrNull { it.contains("view", true) }.orEmpty()
                            val age = parts.firstOrNull { it.contains("ago", true) || it.contains("Streamed", true) }.orEmpty()
                            val avatar = metaVm?.optJSONObject("image")
                                ?.optJSONObject("decoratedAvatarViewModel")
                                ?.optJSONObject("avatar")
                                ?.optJSONObject("avatarViewModel")
                                ?.optJSONObject("image")
                                ?.optJSONArray("sources")
                                ?.optJSONObject(0)?.optString("url")
                                ?.takeIf { it.isNotBlank() }
                            var durText = ""
                            val overlays = lockup.optJSONObject("contentImage")
                                ?.optJSONObject("thumbnailViewModel")
                                ?.optJSONArray("overlays")
                            if (overlays != null) {
                                for (o in 0 until overlays.length()) {
                                    val badges = overlays.optJSONObject(o)
                                        ?.optJSONObject("thumbnailOverlayBadgeViewModel")
                                        ?.optJSONArray("thumbnailBadges") ?: continue
                                    for (b in 0 until badges.length()) {
                                        val candidate = badges.optJSONObject(b)
                                            ?.optJSONObject("thumbnailBadgeViewModel")
                                            ?.optString("text").orEmpty().trim()
                                        if (candidate.contains(":")) {
                                            durText = candidate
                                            break
                                        }
                                    }
                                    if (durText.isNotEmpty()) break
                                }
                            }
                            appendVideoNode(vid, title, chName, "", avatar, views, age, durText, targetList)
                        }
                    }

                    val keys = node.keys()
                    while (keys.hasNext()) {
                        collectVideos(node.opt(keys.next()), targetList, maxItems)
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        collectVideos(node.opt(i), targetList, maxItems)
                    }
                }
            }
        }

        fun collectPlaylists(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val pr = node.optJSONObject("gridPlaylistRenderer")
                        ?: node.optJSONObject("playlistRenderer")
                    if (pr != null) {
                        val pid = pr.optString("playlistId")
                        val title = extractRunsText(pr.optJSONObject("title"))
                        if (pid.isNotBlank() && title.isNotBlank() && !playlistsById.containsKey(pid)) {
                            val firstVid = pr.optJSONObject("navigationEndpoint")
                                ?.optJSONObject("watchEndpoint")
                                ?.optString("videoId")
                                ?.takeIf { it.length == 11 }
                            playlistsById[pid] = Playlist(
                                id = pid,
                                name = title,
                                videoIds = listOfNotNull(firstVid)
                            )
                        }
                    }
                    val lockup = node.optJSONObject("lockupViewModel")
                    if (lockup != null && lockup.optString("contentType").contains("PLAYLIST", true)) {
                        val pid = lockup.optString("contentId")
                        val title = lockup.optJSONObject("metadata")
                            ?.optJSONObject("lockupMetadataViewModel")
                            ?.optJSONObject("title")
                            ?.optString("content")
                            .orEmpty()
                        if (pid.isNotBlank() && title.isNotBlank() && !playlistsById.containsKey(pid)) {
                            playlistsById[pid] = Playlist(id = pid, name = title, videoIds = emptyList())
                        }
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) {
                        collectPlaylists(node.opt(keys.next()))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        collectPlaylists(node.opt(i))
                    }
                }
            }
        }

        postAuthBrowse("FEsubscriptions")?.let { subsJson ->
            collectVideos(subsJson, homeVideos, maxItems = 40)
        }
        postAuthBrowse("FEwhat_to_watch")?.let { rootJson ->
            collectVideos(rootJson, homeVideos, maxItems = 60)
        }
        postAuthBrowse("FElibrary")?.let { libJson ->
            collectPlaylists(libJson)
            val libVids = mutableListOf<Video>()
            collectVideos(libJson, libVids, maxItems = 20)
            libVids.forEach { v ->
                historyIds += v.id
                if (homeVideos.none { it.id == v.id }) homeVideos += v
            }
        }

        AuthenticatedAccountSync(
            homeVideos = homeVideos,
            channels = channelsById.values.toList(),
            playlists = playlistsById.values.toList(),
            historyVideoIds = historyIds
        )
    }

}
