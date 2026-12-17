package com.velotube.data

import android.text.Html
import android.util.Log
import android.util.LruCache
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

data class CaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object CaptionEngine {
    private const val TAG = "CaptionEngine"
    private const val MAX_CAPTION_BYTES = 2 * 1024 * 1024
    private val cache = LruCache<String, List<CaptionCue>>(32)

    suspend fun loadCues(rawUrl: String): List<CaptionCue> = withContext(Dispatchers.IO) {
        if (rawUrl.isBlank() || !SecurityGuards.isTrustedMediaOrCaptionHttpsUrl(rawUrl)) {
            return@withContext emptyList()
        }
        cache.get(rawUrl)?.let { return@withContext it }

        val vttUrl = if (rawUrl.contains(Regex("[?&]fmt=[^&]+"))) {
            rawUrl.replace(Regex("([?&])fmt=[^&]+"), "$1fmt=vtt")
        } else if (rawUrl.contains("?")) {
            "$rawUrl&fmt=vtt"
        } else {
            "$rawUrl?fmt=vtt"
        }

        val candidates = listOf(vttUrl, rawUrl).distinct()

        for (url in candidates) {
            if (!SecurityGuards.isTrustedMediaOrCaptionHttpsUrl(url)) continue
            val parsed = runCatching {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
                    .get()
                if (SecurityGuards.isTrustedYouTubeHttpsUrl(url)) {
                    NewPipeEngine.youtubeCookies?.let { reqBuilder.header("Cookie", it) }
                }
                NewPipeEngine.sharedOkHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.byteStream()?.use {
                        SecurityGuards.readBoundedText(it, MAX_CAPTION_BYTES)
                    }.orEmpty()
                    if (body.isBlank()) return@use emptyList()
                    val rawCues = when {
                        body.contains("WEBVTT") -> parseVtt(body)
                        else -> parseXmlCaptions(body)
                    }
                    rawCues.sortedBy { it.startMs }
                }
            }.onFailure {
                Log.w(TAG, "Caption load failed")
            }.getOrDefault(emptyList())

            if (parsed.isNotEmpty()) {
                Log.i(TAG, "Loaded ${parsed.size} caption cues")
                cache.put(rawUrl, parsed)
                return@withContext parsed
            }
        }
        Log.w(TAG, "No caption cues parsed")
        emptyList()
    }

    fun activeCueAt(cues: List<CaptionCue>, positionMs: Long): String? {
        if (cues.isEmpty()) return null
        var low = 0
        var high = cues.lastIndex
        var candidate = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (cues[mid].startMs <= positionMs) {
                candidate = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        var idx = candidate
        while (idx >= 0) {
            val cue = cues[idx]
            if (positionMs in cue.startMs..cue.endMs) return cue.text
            if (positionMs - cue.startMs > 30_000L) break
            idx--
        }
        return null
    }

    private fun parseVtt(raw: String): List<CaptionCue> {
        val lines = raw.replace("\r\n", "\n").split("\n")
        val cues = mutableListOf<CaptionCue>()
        val tsRegex = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})""")
        var i = 0
        while (i < lines.size) {
            val m = tsRegex.find(lines[i])
            if (m != null) {
                val startMs = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
                val endMs = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
                i++
                val textLines = mutableListOf<String>()
                while (i < lines.size && lines[i].isNotBlank()) {
                    textLines += cleanText(lines[i])
                    i++
                }
                val text = textLines.filter { it.isNotBlank() }.joinToString("\n").trim()
                if (text.isNotBlank() && endMs > startMs) {
                    cues += CaptionCue(startMs, endMs, text)
                }
            } else {
                i++
            }
        }
        return cues
    }

    private fun parseXmlCaptions(raw: String): List<CaptionCue> {
        val cues = mutableListOf<CaptionCue>()
        runCatching {
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(raw))
            }
            var eventType = parser.eventType
            var inCue = false
            var cueTag = ""
            var startMs = 0L
            var endMs = 0L
            val textBuf = StringBuilder()

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name?.lowercase().orEmpty()
                        if (!inCue && (name == "p" || name == "text")) {
                            val beginAttr = parser.getAttributeValue(null, "begin")
                            val endAttr = parser.getAttributeValue(null, "end")
                            val startAttr = parser.getAttributeValue(null, "start")
                            val durAttr = parser.getAttributeValue(null, "dur")
                            val tAttr = parser.getAttributeValue(null, "t")
                            val dAttr = parser.getAttributeValue(null, "d")

                            val parsedRange: Pair<Long, Long>? = when {
                                beginAttr != null && endAttr != null -> {
                                    val s = parseClockOrSeconds(beginAttr)
                                    val e = parseClockOrSeconds(endAttr)
                                    if (e > s) s to e else null
                                }
                                startAttr != null -> {
                                    val s = ((startAttr.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                                    val d = ((durAttr?.toDoubleOrNull() ?: 2.5) * 1000.0).toLong().coerceAtLeast(800L)
                                    s to (s + d)
                                }
                                tAttr != null -> {
                                    val s = tAttr.toLongOrNull() ?: 0L
                                    val d = (dAttr?.toLongOrNull() ?: 2500L).coerceAtLeast(800L)
                                    s to (s + d)
                                }
                                else -> null
                            }
                            if (parsedRange != null) {
                                inCue = true
                                cueTag = name
                                startMs = parsedRange.first
                                endMs = parsedRange.second
                                textBuf.setLength(0)
                            }
                        } else if (inCue && name == "br") {
                            textBuf.append('\n')
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inCue) {
                            textBuf.append(parser.text.orEmpty())
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val name = parser.name?.lowercase().orEmpty()
                        if (inCue && name == cueTag) {
                            val cleaned = cleanText(textBuf.toString())
                            if (cleaned.isNotBlank() && endMs > startMs) {
                                cues += CaptionCue(startMs, endMs, cleaned)
                            }
                            inCue = false
                            cueTag = ""
                            textBuf.setLength(0)
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return cues
    }

    private fun parseClockOrSeconds(ts: String): Long {
        val trimmed = ts.trim()
        if (trimmed.endsWith("s")) {
            return ((trimmed.removeSuffix("s").toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
        }
        val m = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{1,3})""").find(trimmed) ?: return 0L
        val msStr = m.groupValues[4].padEnd(3, '0')
        return toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], msStr)
    }

    private fun toMs(hRaw: String, mRaw: String, sRaw: String, msRaw: String): Long {
        val h = hRaw.removeSuffix(":").toLongOrNull() ?: 0L
        val m = mRaw.toLongOrNull() ?: 0L
        val s = sRaw.toLongOrNull() ?: 0L
        val ms = msRaw.toLongOrNull() ?: 0L
        return ((h * 3600L + m * 60L + s) * 1000L) + ms
    }

    private fun cleanText(input: String): String {
        val noTags = input.replace(Regex("<[^>]+>"), "")
        return Html.fromHtml(noTags, Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace("\u00A0", " ")
            .trim()
    }
}
