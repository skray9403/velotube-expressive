package com.velotube.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import com.velotube.data.SecurityGuards
import java.io.IOException

/**
 * Wraps an [HttpDataSource] and splits unbounded or large requests to YouTube's
 * googlevideo.com CDN into bounded 2 MiB HTTP Range chunks.
 *
 * YouTube's ANDROID/IOS 10-bit HDR endpoints (VP9.2 itags 330-337 & AV1 HDR itags 694-702)
 * return HTTP 403 on unbounded GET requests but serve HTTP 206 at full speed for bounded
 * Range chunks with Content-Range headers.
 */
@UnstableApi
class YouTubeRangeDataSource(
    private val upstream: HttpDataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE
) : DataSource {

    companion object {
        const val DEFAULT_CHUNK_SIZE = 2L * 1024L * 1024L // 2 MiB
    }

    class Factory(
        private val upstreamFactory: HttpDataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            YouTubeRangeDataSource(upstreamFactory.createDataSource(), chunkSizeBytes)
    }

    private var chunkedMode = false
    private var baseSpec: DataSpec? = null
    private var currentPos = 0L
    private var requestedLength = C.LENGTH_UNSET.toLong()
    private var totalResourceLength = C.LENGTH_UNSET.toLong()
    private var bytesReadTotal = 0L
    private var upstreamOpened = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        val host = dataSpec.uri.host.orEmpty()
        val isGoogleVideo = SecurityGuards.matchesDomain(host, "googlevideo.com")
        val needsChunking = isGoogleVideo &&
            (dataSpec.length == C.LENGTH_UNSET.toLong() || dataSpec.length > chunkSizeBytes)

        chunkedMode = needsChunking
        if (!needsChunking) {
            upstreamOpened = true
            return upstream.open(dataSpec)
        }

        baseSpec = dataSpec
        currentPos = dataSpec.position
        requestedLength = dataSpec.length
        totalResourceLength = C.LENGTH_UNSET.toLong()
        bytesReadTotal = 0L

        openNextChunk()

        return when {
            requestedLength != C.LENGTH_UNSET.toLong() -> requestedLength
            totalResourceLength > currentPos -> totalResourceLength - currentPos
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    @Throws(IOException::class)
    private fun openNextChunk(): Boolean {
        val spec = baseSpec ?: return false
        if (totalResourceLength != C.LENGTH_UNSET.toLong() && currentPos >= totalResourceLength) {
            return false
        }
        val remainingRequested = if (requestedLength != C.LENGTH_UNSET.toLong()) {
            (requestedLength - bytesReadTotal).coerceAtLeast(0L)
        } else {
            Long.MAX_VALUE
        }
        if (remainingRequested == 0L) return false

        val remainingResource = if (totalResourceLength != C.LENGTH_UNSET.toLong()) {
            (totalResourceLength - currentPos).coerceAtLeast(0L)
        } else {
            Long.MAX_VALUE
        }
        if (remainingResource == 0L) return false

        val nextLen = minOf(chunkSizeBytes, remainingRequested, remainingResource)
        val chunkSpec = spec.buildUpon()
            .setPosition(currentPos)
            .setLength(nextLen)
            .build()

        closeUpstreamQuietly()
        upstreamOpened = true
        val openedLen = upstream.open(chunkSpec)

        if (totalResourceLength == C.LENGTH_UNSET.toLong()) {
            val contentRange = upstream.responseHeaders.entries
                .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                ?.value?.firstOrNull()
            val parsedTotal = contentRange?.substringAfter('/', "")?.trim()?.toLongOrNull()
            if (parsedTotal != null && parsedTotal > 0L) {
                totalResourceLength = parsedTotal
            } else if (openedLen != C.LENGTH_UNSET.toLong() && openedLen < nextLen) {
                totalResourceLength = currentPos + openedLen
            }
        }
        return true
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!chunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        while (true) {
            val read = upstream.read(buffer, offset, length)
            if (read != C.RESULT_END_OF_INPUT) {
                currentPos += read
                bytesReadTotal += read
                return read
            }
            if (!openNextChunk()) {
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: baseSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    @Throws(IOException::class)
    override fun close() {
        baseSpec = null
        chunkedMode = false
        closeUpstreamQuietly()
    }

    private fun closeUpstreamQuietly() {
        if (upstreamOpened) {
            upstreamOpened = false
            try {
                upstream.close()
            } catch (_: IOException) {
            }
        }
    }
}
