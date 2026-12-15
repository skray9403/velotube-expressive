package com.velotube.data

import android.text.Html
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class CaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object CaptionEngine {
    private const val TAG = "CaptionEngine"
    private val cache = LruCache<String, List<CaptionCue>>(32)

    suspend fun loadCues(rawUrl: String): List<CaptionCue> = withContext(Dispatchers.IO) {
        if (rawUrl.isBlank()) return@withContext emptyList()
        cache.get(rawUrl)?.let { return@withContext it }

        val candidates = buildList {
            if (!rawUrl.contains("fmt=")) {
                add(if (rawUrl.contains("?")) "$rawUrl&fmt=vtt" else "$rawUrl?fmt=vtt")
            }
            add(rawUrl)
        }

        for (url in candidates) {
            val parsed = runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
                    NewPipeEngine.youtubeCookies?.let { setRequestProperty("Cookie", it) }
                }
                if (conn.responseCode !in 200..299) return@runCatching emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                if (body.contains("WEBVTT")) parseVtt(body) else parseTimedTextXml(body)
            }.onFailure {
                Log.w(TAG, "Caption load failed for $url: ${it.message}")
            }.getOrDefault(emptyList())

            if (parsed.isNotEmpty()) {
                cache.put(rawUrl, parsed)
                return@withContext parsed
            }
        }
        emptyList()
    }

    fun activeCueAt(cues: List<CaptionCue>, positionMs: Long): String? {
        if (cues.isEmpty()) return null
        val match = cues.lastOrNull { positionMs in it.startMs..it.endMs }
        return match?.text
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

    private fun parseTimedTextXml(raw: String): List<CaptionCue> {
        val cues = mutableListOf<CaptionCue>()
        val textTag = Regex("""<text\s+[^>]*start="([0-9.]+)"[^>]*(?:dur="([0-9.]+)")?[^>]*>(.*?)</text>""", RegexOption.DOT_MATCHES_ALL)
        textTag.findAll(raw).forEach { m ->
            val startMs = ((m.groupValues[1].toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
            val durMs = ((m.groupValues[2].toDoubleOrNull() ?: 2.5) * 1000.0).toLong().coerceAtLeast(800L)
            val txt = cleanText(m.groupValues[3])
            if (txt.isNotBlank()) cues += CaptionCue(startMs, startMs + durMs, txt)
        }
        if (cues.isNotEmpty()) return cues

        val pTag = Regex("""<p\s+[^>]*t="(\d+)"[^>]*(?:d="(\d+)")?[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
        pTag.findAll(raw).forEach { m ->
            val startMs = m.groupValues[1].toLongOrNull() ?: 0L
            val durMs = (m.groupValues[2].toLongOrNull() ?: 2500L).coerceAtLeast(800L)
            val txt = cleanText(m.groupValues[3])
            if (txt.isNotBlank()) cues += CaptionCue(startMs, startMs + durMs, txt)
        }
        return cues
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
