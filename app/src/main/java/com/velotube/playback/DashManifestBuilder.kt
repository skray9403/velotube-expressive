package com.velotube.playback

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import com.velotube.data.AudioTrackOption
import com.velotube.data.VideoQualityOption
import java.io.ByteArrayInputStream

@OptIn(UnstableApi::class)
object DashManifestBuilder {
    private const val TAG = "DashManifestBuilder"

    fun buildDashMediaSourceOrNull(
        videoId: String,
        durationSec: Int,
        videoQualities: List<VideoQualityOption>,
        audioTracks: List<AudioTrackOption>,
        dataSourceFactory: DataSource.Factory,
        mediaMetadata: MediaMetadata,
        supportsHdr: Boolean
    ): DashMediaSource? {
        if (durationSec <= 0) return null

        val dashVideos = videoQualities.filter { v ->
            !v.isMuxed &&
                v.initEnd > 0L &&
                v.indexEnd > 0L &&
                v.mimeType.startsWith("video/") &&
                (supportsHdr || !v.isHdr)
        }
        val dashAudios = audioTracks.filter { a ->
            a.initEnd > 0L &&
                a.indexEnd > 0L &&
                a.mimeType.startsWith("audio/")
        }

        if (dashVideos.isEmpty() || dashAudios.isEmpty()) return null

        return runCatching {
            val xml = createMpdXml(durationSec, dashVideos, dashAudios)
            val manifestUri = Uri.parse("https://velotube.local/$videoId.mpd")
            val manifest = DashManifestParser().parse(
                manifestUri,
                ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8))
            )
            val mediaItem = MediaItem.Builder()
                .setMediaId(videoId)
                .setUri(manifestUri)
                .setMediaMetadata(mediaMetadata)
                .build()
            DashMediaSource.Factory(dataSourceFactory)
                .createMediaSource(manifest, mediaItem)
        }.onFailure {
            Log.w(TAG, "Client-side DASH MPD synthesis skipped for $videoId: ${it.message}")
        }.getOrNull()
    }

    private fun createMpdXml(
        durationSec: Int,
        videos: List<VideoQualityOption>,
        audios: List<AudioTrackOption>
    ): String {
        val sb = StringBuilder(4096)
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.append(
            "<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" " +
                "profiles=\"urn:mpeg:dash:profile:full:2011\" " +
                "type=\"static\" minBufferTime=\"PT1.5S\" " +
                "mediaPresentationDuration=\"PT${durationSec}S\">"
        )
        sb.append("<Period>")

        var setId = 0
        videos.groupBy { it.mimeType }.forEach { (mime, group) ->
            sb.append("<AdaptationSet id=\"${setId++}\" mimeType=\"${escapeXml(mime)}\" contentType=\"video\" subsegmentAlignment=\"true\">")
            group.forEachIndexed { idx, v ->
                val width = v.width.takeIf { it > 0 } ?: (v.height * 16 / 9)
                val bw = v.bitrate.coerceAtLeast(250_000)
                val codecs = v.codec.ifBlank { if (mime.contains("webm")) "vp9" else "avc1.640028" }
                sb.append(
                    "<Representation id=\"v_${idx}_${v.height}_${v.fps}\" " +
                        "codecs=\"${escapeXml(codecs)}\" " +
                        "bandwidth=\"$bw\" width=\"$width\" height=\"${v.height}\" frameRate=\"${v.fps}\">"
                )
                sb.append("<BaseURL>${escapeXml(v.url)}</BaseURL>")
                sb.append("<SegmentBase indexRange=\"${v.indexStart}-${v.indexEnd}\">")
                sb.append("<Initialization range=\"${v.initStart}-${v.initEnd}\"/>")
                sb.append("</SegmentBase>")
                sb.append("</Representation>")
            }
            sb.append("</AdaptationSet>")
        }

        audios.groupBy { it.mimeType }.forEach { (mime, group) ->
            sb.append("<AdaptationSet id=\"${setId++}\" mimeType=\"${escapeXml(mime)}\" contentType=\"audio\" subsegmentAlignment=\"true\">")
            group.forEachIndexed { idx, a ->
                val bw = (a.bitrate * 1000).coerceAtLeast(64_000)
                val codecs = a.codec.ifBlank { if (mime.contains("webm")) "opus" else "mp4a.40.2" }
                sb.append(
                    "<Representation id=\"a_${idx}\" " +
                        "codecs=\"${escapeXml(codecs)}\" " +
                        "bandwidth=\"$bw\">"
                )
                sb.append("<AudioChannelConfiguration schemeIdUri=\"urn:mpeg:dash:23003:3:audio_channel_configuration:2011\" value=\"2\"/>")
                sb.append("<BaseURL>${escapeXml(a.url)}</BaseURL>")
                sb.append("<SegmentBase indexRange=\"${a.indexStart}-${a.indexEnd}\">")
                sb.append("<Initialization range=\"${a.initStart}-${a.initEnd}\"/>")
                sb.append("</SegmentBase>")
                sb.append("</Representation>")
            }
            sb.append("</AdaptationSet>")
        }

        sb.append("</Period></MPD>")
        return sb.toString()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
