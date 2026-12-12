package com.velotube.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.velotube.data.NewPipeEngine
import com.velotube.data.StoryboardSheet
import com.velotube.model.formatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

private object StoryboardBitmapCache {
    private val cache = LruCache<String, Bitmap>(10)

    suspend fun load(url: String): Bitmap? {
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).get().build()
                NewPipeEngine.sharedOkHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                        cache.put(url, bmp)
                    }
                }
            }.getOrNull()
        }
    }
}

@Composable
fun StoryboardScrubPreview(
    storyboards: List<StoryboardSheet>,
    positionSec: Int,
    chapterTitle: String?,
    modifier: Modifier = Modifier
) {
    val sheet = storyboards.firstOrNull()
    val frameInfo = remember(sheet, positionSec) {
        if (sheet == null || sheet.durationPerFrameMs <= 0) null
        else {
            val frameIdx = ((positionSec * 1000L) / sheet.durationPerFrameMs)
                .toInt()
                .coerceIn(0, (sheet.totalCount - 1).coerceAtLeast(0))
            val perPage = (sheet.framesPerPageX * sheet.framesPerPageY).coerceAtLeast(1)
            val pageIdx = (frameIdx / perPage).coerceIn(0, (sheet.urls.size - 1).coerceAtLeast(0))
            val inPage = frameIdx % perPage
            val col = inPage % sheet.framesPerPageX
            val row = inPage / sheet.framesPerPageX
            Triple(sheet.urls[pageIdx], col, row)
        }
    }

    var sheetBitmap by remember(frameInfo?.first) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(frameInfo?.first) {
        val url = frameInfo?.first ?: return@LaunchedEffect
        sheetBitmap = StoryboardBitmapCache.load(url)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (sheet != null && frameInfo != null && sheetBitmap != null) {
            val bmp = sheetBitmap!!
            val imageBmp = remember(bmp) { bmp.asImageBitmap() }
            val srcW = (bmp.width / sheet.framesPerPageX).coerceAtLeast(1)
            val srcH = (bmp.height / sheet.framesPerPageY).coerceAtLeast(1)
            val srcX = (frameInfo.second * srcW).coerceIn(0, (bmp.width - srcW).coerceAtLeast(0))
            val srcY = (frameInfo.third * srcH).coerceIn(0, (bmp.height - srcH).coerceAtLeast(0))

            Surface(
                color = Color.Black,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                shadowElevation = 10.dp,
                modifier = Modifier.size(width = 136.dp, height = 76.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    drawImage(
                        image = imageBmp,
                        srcOffset = IntOffset(srcX, srcY),
                        srcSize = IntSize(srcW, srcH),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt())
                    )
                }
            }
        }

        Surface(
            color = Color.Black.copy(alpha = 0.82f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Text(
                text = if (!chapterTitle.isNullOrBlank()) {
                    "${formatTime(positionSec)} · $chapterTitle"
                } else {
                    formatTime(positionSec)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
