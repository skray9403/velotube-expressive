package com.velotube.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velotube.model.VeloTubeUiState
import com.velotube.model.Video
import com.velotube.model.formatCount
import com.velotube.model.formatTime
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.VeloIcons
import com.velotube.ui.components.VideoThumbnailArtwork
import com.velotube.ui.theme.LocalVeloTubeColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WatchScreen(
    videoId: String,
    state: VeloTubeUiState,
    progressFlow: StateFlow<Map<String, Float>>,
    bottomPadding: PaddingValues,
    onMinimize: () -> Unit,
    onToggleCaptions: () -> Unit,
    onCastClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleDislike: (String) -> Unit,
    onToggleWatchLater: (String) -> Unit,
    onOpenPlaylistMenu: (String) -> Unit,
    onShareVideo: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val video = state.videos.firstOrNull { it.id == videoId } ?: return
    val channel = state.channelFor(video.channelId)
    val progressMap by progressFlow.collectAsStateWithLifecycle()
    val progress = progressMap[video.id] ?: video.initialProgress
    val isLiked = video.id in state.likedIds
    val isDisliked = video.id in state.dislikedIds
    val isInWatchLater = video.id in state.watchLaterIds
    val isSubscribed = channel.id in state.subscribedChannelIds
    val comments = state.commentsByVideoId[video.id].orEmpty()
    val upNext = remember(state.visibleVideos, video.id) {
        state.visibleVideos.filterNot { it.id == video.id }
    }

    var commentDraft by remember(video.id) { mutableStateOf("") }
    var showCommentsSheet by rememberSaveable(video.id) { mutableStateOf(false) }

    // Live vertical drag offset for swipe-up (fullscreen) & swipe-down (mini-player / exit fullscreen)
    val dragOffsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    val onVerticalDragDelta: (Float) -> Unit = { dy ->
        scope.launch {
            val next = (dragOffsetY.value + dy).coerceIn(-220f, 320f)
            dragOffsetY.snapTo(next)
        }
    }
    val onVerticalDragEnd: () -> Unit = {
        val offset = dragOffsetY.value
        scope.launch {
            when {
                !state.isFullscreen && offset < -swipeThresholdPx -> {
                    dragOffsetY.snapTo(0f)
                    onSetFullscreen(true)
                }
                state.isFullscreen && offset > swipeThresholdPx -> {
                    dragOffsetY.snapTo(0f)
                    onSetFullscreen(false)
                }
                !state.isFullscreen && offset > swipeThresholdPx -> {
                    dragOffsetY.animateTo(260f, animationSpec = spatialSpring)
                    dragOffsetY.snapTo(0f)
                    onMinimize()
                }
                else -> {
                    dragOffsetY.animateTo(0f, animationSpec = spatialSpring)
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .graphicsLayer {
                    val drag = dragOffsetY.value
                    if (drag > 0f && !state.isFullscreen) {
                        translationY = drag * 0.45f
                        val s = (1f - (drag / 1800f)).coerceIn(0.92f, 1f)
                        scaleX = s
                        scaleY = s
                    } else if (drag < 0f && !state.isFullscreen) {
                        val s = (1f + (-drag / 2400f)).coerceIn(1f, 1.05f)
                        scaleX = s
                        scaleY = s
                    }
                }
        ) {
            // Single persistent PlayerSurface: expands to fillMaxSize() when fullscreen so WebView never reloads!
            PlayerSurface(
                video = video,
                progress = progress,
                isPlaying = state.isPlaying,
                captionsEnabled = state.captionsEnabled,
                showSponsorSegment = state.settings.sponsorBlockAutoSkip,
                isFullscreen = state.isFullscreen,
                onMinimize = {
                    if (state.isFullscreen) onSetFullscreen(false) else onMinimize()
                },
                onToggleCaptions = onToggleCaptions,
                onCastClick = onCastClick,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBySeconds = onSeekBySeconds,
                onSeekToFraction = onSeekToFraction,
                onToggleFullscreen = { onSetFullscreen(!state.isFullscreen) },
                onVerticalDragDelta = onVerticalDragDelta,
                onVerticalDragEnd = onVerticalDragEnd,
                modifier = if (state.isFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                }
            )

            if (!state.isFullscreen) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        top = 16.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "video_meta") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${video.viewsLabel} · ${video.ageLabel} · ${video.tag}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item(key = "channel_row") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenChannel(channel.id) }
                                    .semantics(mergeDescendants = true) {}
                                    .padding(vertical = 4.dp)
                            ) {
                                ChannelAvatar(channel = channel, size = 42.dp, onClick = null)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = channel.subscriberCount,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }

                            ExpressiveTogglePill(
                                checked = isSubscribed,
                                onCheckedChange = { onToggleSubscribe(channel.id) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                checkedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                checkedContentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Text(
                                    text = if (isSubscribed) "Subscribed" else "Subscribe",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Like & Dislike count pills + Icon-only Watch later, Save, Share buttons
                    item(key = "action_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item(key = "like_chip") {
                                val likes = video.likesCount + if (isLiked) 1 else 0
                                ExpressiveTogglePill(
                                    checked = isLiked,
                                    onCheckedChange = { onToggleLike(video.id) },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.ThumbUp,
                                        contentDescription = "Like",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(formatCount(likes), style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            if (state.settings.returnYouTubeDislike) {
                                item(key = "dislike_chip") {
                                    val dislikes = video.dislikesCount + if (isDisliked) 1 else 0
                                    ExpressiveTogglePill(
                                        checked = isDisliked,
                                        onCheckedChange = { onToggleDislike(video.id) },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ) {
                                        Icon(
                                            imageVector = VeloIcons.ThumbDown,
                                            contentDescription = "Dislike",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(formatCount(dislikes), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            item(key = "watch_later_icon") {
                                FilledTonalIconButton(
                                    onClick = { onToggleWatchLater(video.id) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = if (isInWatchLater) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        contentColor = if (isInWatchLater) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isInWatchLater) VeloIcons.Bookmark else VeloIcons.BookmarkBorder,
                                        contentDescription = if (isInWatchLater) "Remove from Watch later" else "Watch later",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            item(key = "playlist_icon") {
                                FilledTonalIconButton(
                                    onClick = { onOpenPlaylistMenu(video.id) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.PlaylistAdd,
                                        contentDescription = "Save to playlist",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            item(key = "share_icon") {
                                FilledTonalIconButton(
                                    onClick = { onShareVideo(video.id) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.Share,
                                        contentDescription = "Share",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact comments teaser card -> opens ModalBottomSheet with real YouTube comments
                    item(key = "comments_teaser") {
                        Surface(
                            onClick = { showCommentsSheet = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (comments.isNotEmpty()) "Comments · ${comments.size}" else "Comments",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val first = comments.firstOrNull()
                                Text(
                                    text = if (first != null) "${first.author}: ${first.text}" else "Loading comments…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item(key = "up_next_header") {
                        Text(
                            text = "Up next",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    items(upNext, key = { "next_${it.id}" }, contentType = { "up_next_row" }) { nextVideo ->
                        val nextChannel = state.channelFor(nextVideo.channelId)
                        Surface(
                            onClick = { onOpenVideo(nextVideo.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                VideoThumbnailArtwork(
                                    video = nextVideo,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = nextVideo.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nextChannel.name} · ${nextVideo.durationFormatted}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCommentsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCommentsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Comments (${comments.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = { Text("Add a comment") },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                onAddComment(video.id, commentDraft)
                                commentDraft = ""
                            },
                            enabled = commentDraft.isNotBlank()
                        ) {
                            Text("Post")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.height(360.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${comment.author} · ${comment.age}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerSurface(
    video: Video,
    progress: Float,
    isPlaying: Boolean,
    captionsEnabled: Boolean,
    showSponsorSegment: Boolean,
    isFullscreen: Boolean,
    onMinimize: () -> Unit,
    onToggleCaptions: () -> Unit,
    onCastClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val playButtonCorner by animateDpAsState(
        targetValue = if (isPlaying) 14.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "playMorphCorner"
    )
    val elapsedSec = (progress.coerceIn(0f, 1f) * video.durationSec).toInt()

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = Color.Black,
        modifier = modifier
    ) {
        if (video.isRealYouTube) {
            Box(modifier = Modifier.fillMaxSize()) {
                YouTubeEmbedPlayer(
                    videoId = video.id,
                    captionsEnabled = captionsEnabled,
                    onVerticalDragDelta = onVerticalDragDelta,
                    onVerticalDragEnd = onVerticalDragEnd,
                    modifier = Modifier.fillMaxSize()
                )
                // YouTube-aligned top controls: Minimize top-left; Cast, CC, HD top-right
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = onMinimize) {
                        Icon(
                            imageVector = VeloIcons.KeyboardArrowDown,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Minimize player",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onCastClick) {
                        Icon(
                            imageVector = VeloIcons.Cast,
                            contentDescription = "Cast video",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onToggleCaptions) {
                        Icon(
                            imageVector = if (captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                            contentDescription = if (captionsEnabled) "Turn off captions" else "Turn on captions",
                            tint = if (captionsEnabled) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    Surface(
                        color = extendedColors.onDarkScrim,
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "HD",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // YouTube-aligned bottom-right Fullscreen toggle
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 2.dp)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                        tint = Color.White
                    )
                }
            }
            return@Surface
        }

        // Offline / simulated fallback player with matching vertical swipe gestures & YouTube button placement
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isFullscreen) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount -> onVerticalDragDelta(dragAmount) },
                        onDragEnd = onVerticalDragEnd,
                        onDragCancel = onVerticalDragEnd
                    )
                }
        ) {
            VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.52f),
                                Color.Black.copy(alpha = 0.2f),
                                Color.Black.copy(alpha = 0.80f)
                            )
                        )
                    )
            )

            // Top row: Minimize left; Cast, CC, Quality right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(
                        imageVector = VeloIcons.KeyboardArrowDown,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Minimize player",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCastClick) {
                    Icon(
                        imageVector = VeloIcons.Cast,
                        contentDescription = "Cast video",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onToggleCaptions) {
                    Icon(
                        imageVector = if (captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                        contentDescription = if (captionsEnabled) "Turn off captions" else "Turn on captions",
                        tint = if (captionsEnabled) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                Surface(
                    color = extendedColors.onDarkScrim,
                    shape = CircleShape,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = video.qualityBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                FilledTonalIconButton(
                    onClick = { onSeekBySeconds(-10) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = VeloIcons.Replay10,
                        contentDescription = "Rewind 10 seconds"
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(playButtonCorner),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { onSeekBySeconds(10) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = VeloIcons.Forward10,
                        contentDescription = "Forward 10 seconds"
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (captionsEnabled) {
                    Surface(
                        color = extendedColors.onDarkScrim,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = video.captionLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                            setProgress { targetValue ->
                                onSeekToFraction(targetValue.coerceIn(0f, 1f))
                                true
                            }
                        }
                        .pointerInput(video.id) {
                            detectTapGestures { offset ->
                                if (size.width > 0) {
                                    onSeekToFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                        .pointerInput(video.id) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                if (size.width > 0) {
                                    onSeekToFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LinearWavyProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        amplitude = { if (isPlaying) 1f else 0f },
                        color = extendedColors.brandRed,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val segment = video.sponsorSegment
                    if (showSponsorSegment && segment != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        ) {
                            if (segment.startFraction > 0f) {
                                Spacer(Modifier.weight(segment.startFraction))
                            }
                            Box(
                                modifier = Modifier
                                    .weight((segment.endFraction - segment.startFraction).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(extendedColors.sponsorGreen)
                            )
                            if (segment.endFraction < 1f) {
                                Spacer(Modifier.weight((1f - segment.endFraction).coerceAtLeast(0.01f)))
                            }
                        }
                    }
                }

                // Bottom row: Elapsed / Duration left, Fullscreen bottom-right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatTime(elapsedSec)} / ${video.durationFormatted}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

private class SwipeableYouTubeWebView(
    context: Context
) : WebView(context) {
    var onVerticalDragDelta: (Float) -> Unit = {}
    var onVerticalDragEnd: () -> Unit = {}

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f
    private var isDraggingVertically = false

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX
                downY = ev.rawY
                lastY = ev.rawY
                isDraggingVertically = false
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = abs(ev.rawX - downX)
                val totalDy = abs(ev.rawY - downY)
                if (!isDraggingVertically && totalDy > touchSlop && totalDy > totalDx * 1.35f) {
                    isDraggingVertically = true
                    // Cancel WebView's internal touch sequence cleanly
                    val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                }
                if (isDraggingVertically) {
                    val dy = ev.rawY - lastY
                    lastY = ev.rawY
                    onVerticalDragDelta(dy)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDraggingVertically) {
                    isDraggingVertically = false
                    onVerticalDragEnd()
                    return true
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbedPlayer(
    videoId: String,
    captionsEnabled: Boolean,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val embedKey = "$videoId:$captionsEnabled"
    val appOrigin = "https://com.velotube"
    val iframeHtml = remember(videoId, captionsEnabled) {
        val cc = if (captionsEnabled) 1 else 0
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body, #player { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            function onYouTubeIframeAPIReady() {
              new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: '$videoId',
                host: 'https://www.youtube.com',
                playerVars: {
                  autoplay: 1,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  fs: 0,
                  cc_load_policy: $cc,
                  origin: '$appOrigin'
                },
                events: {
                  onReady: function(e) {
                    try { e.target.playVideo(); } catch (_) {}
                  },
                  onError: function(e) {
                    window.location.replace('https://m.youtube.com/watch?v=$videoId');
                  }
                }
              });
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    AndroidView(
        factory = { context ->
            SwipeableYouTubeWebView(context).apply {
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                setBackgroundColor(AndroidColor.BLACK)
                val webView = this
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(webView, true)
                }
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webChromeClient = object : WebChromeClient() {
                    override fun getDefaultVideoPoster(): Bitmap =
                        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                }
                webViewClient = WebViewClient()
                this.onVerticalDragDelta = onVerticalDragDelta
                this.onVerticalDragEnd = onVerticalDragEnd
                tag = embedKey
                loadDataWithBaseURL("$appOrigin/", iframeHtml, "text/html", "utf-8", null)
            }
        },
        update = { webView ->
            webView.onVerticalDragDelta = onVerticalDragDelta
            webView.onVerticalDragEnd = onVerticalDragEnd
            if (webView.tag != embedKey) {
                webView.tag = embedKey
                webView.loadDataWithBaseURL("$appOrigin/", iframeHtml, "text/html", "utf-8", null)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.destroy()
        },
        modifier = modifier
    )
}
