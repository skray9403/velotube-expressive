package com.velotube.data

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import kotlin.math.min

/**
 * Wraps ExoPlayer's HttpDataSource to issue bounded HTTP Range chunks (default 1 MB).
 * YouTube's IOS adaptive CDN returns HTTP 403 on unbounded requests (`bytes=0-` or no Range),
 * but serves full-speed HTTP 206 Partial Content on bounded byte ranges.
 */
@OptIn(UnstableApi::class)
class ChunkedYouTubeDataSource(
    private val upstream: HttpDataSource,
    private val chunkSizeBytes: Long = 1024L * 1024L
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(
        private val userAgent: String,
        private val chunkSizeBytes: Long = 1024L * 1024L
    ) : DataSource.Factory {
        private val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(false)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)

        override fun createDataSource(): DataSource =
            ChunkedYouTubeDataSource(httpFactory.createDataSource(), chunkSizeBytes)
    }

    private var baseSpec: DataSpec? = null
    private var currentPosition: Long = 0L
    private var bytesRemainingTotal: Long = C.LENGTH_UNSET.toLong()
    private var totalResourceSize: Long = C.LENGTH_UNSET.toLong()
    private var isChunkOpen: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        baseSpec = dataSpec
        currentPosition = dataSpec.position
        bytesRemainingTotal = dataSpec.length
        totalResourceSize = C.LENGTH_UNSET.toLong()

        openNextChunk()
        transferStarted(dataSpec)

        return if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.length
        } else if (totalResourceSize != C.LENGTH_UNSET.toLong()) {
            val remaining = (totalResourceSize - dataSpec.position).coerceAtLeast(0L)
            bytesRemainingTotal = remaining
            remaining
        } else {
            C.LENGTH_UNSET.toLong()
        }
    }

    private fun openNextChunk(): Boolean {
        closeCurrentChunk()
        val spec = baseSpec ?: return false
        if (bytesRemainingTotal == 0L) return false
        if (totalResourceSize != C.LENGTH_UNSET.toLong() && currentPosition >= totalResourceSize) {
            return false
        }

        var nextLen = chunkSizeBytes
        if (bytesRemainingTotal != C.LENGTH_UNSET.toLong()) {
            nextLen = min(nextLen, bytesRemainingTotal)
        }
        if (totalResourceSize != C.LENGTH_UNSET.toLong()) {
            nextLen = min(nextLen, (totalResourceSize - currentPosition).coerceAtLeast(0L))
        }
        if (nextLen <= 0L) return false

        val chunkSpec = spec.buildUpon()
            .setPosition(currentPosition)
            .setLength(nextLen)
            .build()

        upstream.open(chunkSpec)
        isChunkOpen = true

        if (totalResourceSize == C.LENGTH_UNSET.toLong()) {
            val contentRange = upstream.responseHeaders["Content-Range"]?.firstOrNull()
                ?: upstream.responseHeaders["content-range"]?.firstOrNull()
            val slashIdx = contentRange?.lastIndexOf('/') ?: -1
            if (slashIdx > 0 && slashIdx < contentRange!!.length - 1) {
                val parsedTotal = contentRange.substring(slashIdx + 1).trim().toLongOrNull()
                if (parsedTotal != null && parsedTotal > 0L) {
                    totalResourceSize = parsedTotal
                    if (bytesRemainingTotal == C.LENGTH_UNSET.toLong()) {
                        bytesRemainingTotal = (totalResourceSize - currentPosition).coerceAtLeast(0L)
                    }
                }
            }
        }
        return true
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemainingTotal == 0L) return C.RESULT_END_OF_INPUT

        while (true) {
            if (!isChunkOpen) {
                if (!openNextChunk()) return C.RESULT_END_OF_INPUT
            }
            val readCount = upstream.read(buffer, offset, length)
            if (readCount != C.RESULT_END_OF_INPUT) {
                currentPosition += readCount
                if (bytesRemainingTotal != C.LENGTH_UNSET.toLong()) {
                    bytesRemainingTotal = (bytesRemainingTotal - readCount).coerceAtLeast(0L)
                }
                bytesTransferred(readCount)
                return readCount
            }
            // Current chunk finished — advance to next bounded Range chunk
            closeCurrentChunk()
            if (bytesRemainingTotal == 0L) return C.RESULT_END_OF_INPUT
            if (totalResourceSize != C.LENGTH_UNSET.toLong() && currentPosition >= totalResourceSize) {
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: baseSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        val hadSpec = baseSpec != null
        closeCurrentChunk()
        baseSpec = null
        if (hadSpec) {
            transferEnded()
        }
    }

    private fun closeCurrentChunk() {
        if (isChunkOpen) {
            isChunkOpen = false
            try {
                upstream.close()
            } catch (_: Exception) {
            }
        }
    }
}
