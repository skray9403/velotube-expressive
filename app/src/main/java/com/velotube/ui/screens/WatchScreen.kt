package com.velotube.ui.screens

import android.util.Log
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.PlaybackException
import com.velotube.data.ChunkedYouTubeDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.velotube.model.VeloTubeUiState
import com.velotube.model.Video
import com.velotube.model.formatCount
import com.velotube.model.formatTime
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.VeloIcons
import com.velotube.ui.components.VideoThumbnailArtwork
import com.velotube.ui.theme.LocalVeloTubeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PersistentYouTubePlayerOverlay(
    state: VeloTubeUiState,
    progressFlow: StateFlow<Map<String, Float>>,
    onMinimize: () -> Unit,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onToggleCaptions: () -> Unit,
    onCastClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onLiveProgress: (String, Float) -> Unit,
    onRetryStream: () -> Unit,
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
    val video = state.activeVideo ?: return
    val channel = state.channelFor(video.channelId)
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val extendedColors = LocalVeloTubeColors.current

    val progressMap by progressFlow.collectAsStateWithLifecycle()
    val progress = progressMap[video.id] ?: video.initialProgress

    // Single persistent ExoPlayer instance across Expanded, Fullscreen, and Floating PiP states
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build()
    }
    var isBuffering by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(video.id) { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                Log.i("VeloTubePlayer", "FIRST_FRAME_RENDERED videoId=${video.id} dur=${exoPlayer.duration}")
            }
            override fun onPlayerError(error: PlaybackException) {
                Log.e("VeloTubePlayer", "PLAYER_ERROR: ${error.errorCodeName} ${error.message}", error)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Bind resolved YouTube adaptive/progressive streams to ExoPlayer
    val stream = state.activeStream
    LaunchedEffect(stream?.videoId, stream?.videoUrl) {
        if (stream != null) {
            hasRenderedFirstFrame = false
            val dataSourceFactory = ChunkedYouTubeDataSource.Factory(stream.userAgent)
            val progressiveFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
            val videoSource = progressiveFactory.createMediaSource(MediaItem.fromUri(stream.videoUrl))
            val mediaSource = if (stream.audioUrl != null) {
                val audioSource = progressiveFactory.createMediaSource(MediaItem.fromUri(stream.audioUrl))
                MergingMediaSource(videoSource, audioSource)
            } else {
                videoSource
            }
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = state.isPlaying
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(state.isPlaying) {
        exoPlayer.playWhenReady = state.isPlaying
    }

    // Real 250ms playback progress polling + SponsorBlock auto-skip
    LaunchedEffect(video.id, state.isPlaying, stream?.videoUrl) {
        while (state.isPlaying && stream != null) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0L) {
                val frac = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                val segment = video.sponsorSegment
                if (
                    state.settings.sponsorBlockAutoSkip &&
                    segment != null &&
                    frac in segment.startFraction..segment.endFraction
                ) {
                    val targetMs = ((segment.endFraction + 0.005f).coerceAtMost(0.99f) * dur).toLong()
                    exoPlayer.seekTo(targetMs)
                    onLiveProgress(video.id, (targetMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                } else {
                    onLiveProgress(video.id, frac)
                }
            }
            delay(250L)
        }
    }

    val seekBySeconds: (Int) -> Unit = { deltaSec ->
        val dur = exoPlayer.duration
        if (dur > 0L) {
            val nextMs = (exoPlayer.currentPosition + deltaSec * 1000L).coerceIn(0L, dur)
            exoPlayer.seekTo(nextMs)
            onLiveProgress(video.id, (nextMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
        }
    }
    val seekToFraction: (Float) -> Unit = { frac ->
        val clamped = frac.coerceIn(0f, 1f)
        val dur = exoPlayer.duration
        if (dur > 0L) {
            exoPlayer.seekTo((clamped * dur).toLong())
        }
        onLiveProgress(video.id, clamped)
    }

    // 1:1 morph state: 1f = Expanded Watch screen, 0f = Floating bottom-right 16:9 PiP card
    val expansion = remember { Animatable(if (state.isPlayerExpanded) 1f else 0f) }
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(state.isPlayerExpanded) {
        val target = if (state.isPlayerExpanded) 1f else 0f
        if (abs(expansion.value - target) > 0.001f) {
            expansion.animateTo(target, animationSpec = spatialSpring)
        }
    }

    // Floating PiP horizontal dock state (right edge = 0f, left edge = negative shift)
    val pipHorizOffset = remember { Animatable(0f) }
    var controlsVisible by remember(video.id) { mutableStateOf(true) }
    LaunchedEffect(controlsVisible, state.isPlaying, state.isPlayerExpanded) {
        if (controlsVisible && state.isPlaying && state.isPlayerExpanded) {
            delay(3200L)
            controlsVisible = false
        }
    }

    var upwardPullPx by remember { mutableFloatStateOf(0f) }
    var fullscreenPullDownPx by remember { mutableFloatStateOf(0f) }
    var commentDraft by remember(video.id) { mutableStateOf("") }
    var showCommentsSheet by rememberSaveable(video.id) { mutableStateOf(false) }

    val statusTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val screenWPx = with(density) { screenW.toPx() }
        val screenHPx = with(density) { screenH.toPx() }

        val pipWidthDp = 208.dp
        val pipHeightDp = 117.dp
        val pipMarginEndDp = 12.dp
        val pipBottomClearanceDp = navBottomDp + 90.dp

        val expandedTopDp = if (state.isFullscreen) 0.dp else statusTopDp
        val expandedHeightDp = if (state.isFullscreen) screenH else screenW * (9f / 16f)

        val pipTopDp = (screenH - pipBottomClearanceDp - pipHeightDp).coerceAtLeast(statusTopDp + 16.dp)
        val pipLeftDefaultDp = (screenW - pipWidthDp - pipMarginEndDp).coerceAtLeast(12.dp)
        val maxLeftShiftPx = with(density) { -(pipLeftDefaultDp - 12.dp).toPx().coerceAtLeast(0f) }

        val dragTravelPx = with(density) { (pipTopDp - expandedTopDp).toPx().coerceAtLeast(240f) }
        val e = if (state.isFullscreen) 1f else expansion.value.coerceIn(0f, 1f)
        val isMiniMode = !state.isFullscreen && e < 0.12f

        val playerWidth = lerp(pipWidthDp, screenW, e)
        val playerHeight = lerp(pipHeightDp, expandedHeightDp, e)
        val playerCorner = lerp(16.dp, 0.dp, e)

        val baseX = with(density) { lerp(pipLeftDefaultDp, 0.dp, e).toPx() }
        val playerXPx = baseX + pipHorizOffset.value * (1f - e)
        val playerYPx = with(density) { lerp(pipTopDp, expandedTopDp, e).toPx() } +
            (if (state.isFullscreen) fullscreenPullDownPx.coerceIn(0f, screenHPx * 0.35f) else 0f)

        val metaAlpha = if (state.isFullscreen) 0f else ((e - 0.30f) / 0.70f).coerceIn(0f, 1f)
        val scrimAlpha = if (state.isFullscreen) 1f else ((e - 0.08f) / 0.92f).coerceIn(0f, 1f)

        // 1. Background surface that fades out smoothly 1:1 to reveal Home/Search/You underneath
        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlpha }
                    .background(
                        if (state.isFullscreen) Color.Black else MaterialTheme.colorScheme.background
                    )
            )
        }

        // 2. Watch metadata & comments sheet positioned right below the 16:9 player
        if (metaAlpha > 0.01f && !state.isFullscreen) {
            val isLiked = video.id in state.likedIds
            val isDisliked = video.id in state.dislikedIds
            val isInWatchLater = video.id in state.watchLaterIds
            val isSubscribed = channel.id in state.subscribedChannelIds
            val comments = state.commentsByVideoId[video.id].orEmpty()
            val upNext = remember(state.visibleVideos, video.id) {
                state.visibleVideos.filterNot { it.id == video.id }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .offset {
                        IntOffset(0, (playerYPx + with(density) { playerHeight.toPx() }).roundToInt())
                    }
                    .graphicsLayer { alpha = metaAlpha },
                contentPadding = PaddingValues(
                    top = 14.dp,
                    bottom = navBottomDp + 160.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            text = "${video.viewsLabel} · ${video.ageLabel} · ${video.qualityBadge}",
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
                            ChannelAvatar(channel = channel, size = 40.dp, onClick = null)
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

                // M3E Connected Like/Dislike capsule + Icon-only Watch later, Save, Share
                item(key = "action_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "like_dislike_group") {
                            val likes = video.likesCount + if (isLiked) 1 else 0
                            val dislikes = video.dislikesCount + if (isDisliked) 1 else 0
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp))
                                            .background(
                                                if (isLiked) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                            )
                                            .clickable { onToggleLike(video.id) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = VeloIcons.ThumbUp,
                                            contentDescription = "Like",
                                            tint = if (isLiked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = formatCount(likes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isLiked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (state.settings.returnYouTubeDislike) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(20.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp))
                                                .background(
                                                    if (isDisliked) MaterialTheme.colorScheme.errorContainer else Color.Transparent
                                                )
                                                .clickable { onToggleDislike(video.id) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = VeloIcons.ThumbDown,
                                                contentDescription = "Dislike",
                                                tint = if (isDisliked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = formatCount(dislikes),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isDisliked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "watch_later_icon") {
                            FilledTonalIconButton(
                                onClick = { onToggleWatchLater(video.id) },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (isInWatchLater) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (isInWatchLater) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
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

                // Live comments teaser card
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
                                text = if (first != null) "${first.author}: ${first.text}" else "Add a comment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(key = "up_next_heading") {
                    Text(
                        text = "Up next",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                items(upNext, key = { it.id }) { nextVideo ->
                    val nextChannel = state.channelFor(nextVideo.channelId)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenVideo(nextVideo.id) }
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            VideoThumbnailArtwork(video = nextVideo, modifier = Modifier.fillMaxSize())
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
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

        // 3. The single persistent, 1:1 finger-tracked morphing Video Player Surface
        val verticalDragState = rememberDraggableState { dy ->
            if (state.isFullscreen) {
                fullscreenPullDownPx = (fullscreenPullDownPx + dy).coerceIn(0f, screenHPx * 0.45f)
            } else if (expansion.value >= 0.99f && dy < 0f) {
                upwardPullPx = (upwardPullPx + dy).coerceIn(-240f, 0f)
            } else {
                upwardPullPx = 0f
                val next = (expansion.value - dy / dragTravelPx).coerceIn(0f, 1f)
                scope.launch { expansion.snapTo(next) }
            }
        }

        val horizontalPipDragState = rememberDraggableState { dx ->
            if (isMiniMode) {
                scope.launch {
                    pipHorizOffset.snapTo((pipHorizOffset.value + dx).coerceIn(maxLeftShiftPx - 140f, 220f))
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(playerCorner),
            color = Color.Black,
            tonalElevation = if (isMiniMode) 8.dp else 0.dp,
            shadowElevation = if (isMiniMode) 14.dp else 0.dp,
            border = if (isMiniMode) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier
                .offset { IntOffset(playerXPx.roundToInt(), playerYPx.roundToInt()) }
                .size(width = playerWidth, height = playerHeight)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = verticalDragState,
                    onDragStopped = { velocity ->
                        if (state.isFullscreen) {
                            val shouldExit = fullscreenPullDownPx > with(density) { 56.dp.toPx() } || velocity > 700f
                            fullscreenPullDownPx = 0f
                            if (shouldExit) onSetFullscreen(false)
                        } else if (upwardPullPx < -with(density) { 48.dp.toPx() }) {
                            upwardPullPx = 0f
                            onSetFullscreen(true)
                        } else {
                            upwardPullPx = 0f
                            val shouldMinimize = velocity > 650f || (velocity > -650f && expansion.value < 0.62f)
                            scope.launch {
                                if (shouldMinimize) {
                                    expansion.animateTo(0f, animationSpec = spatialSpring)
                                    onMinimize()
                                } else {
                                    pipHorizOffset.animateTo(0f, animationSpec = spatialSpring)
                                    expansion.animateTo(1f, animationSpec = spatialSpring)
                                    onExpand()
                                }
                            }
                        }
                    }
                )
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = isMiniMode,
                    state = horizontalPipDragState,
                    onDragStopped = { velocity ->
                        scope.launch {
                            when {
                                pipHorizOffset.value > 110f || velocity > 1100f -> {
                                    pipHorizOffset.snapTo(0f)
                                    onDismiss()
                                }
                                pipHorizOffset.value < maxLeftShiftPx * 0.5f -> {
                                    pipHorizOffset.animateTo(maxLeftShiftPx, animationSpec = spatialSpring)
                                }
                                else -> {
                                    pipHorizOffset.animateTo(0f, animationSpec = spatialSpring)
                                }
                            }
                        }
                    }
                )
                .pointerInput(isMiniMode) {
                    detectTapGestures(
                        onTap = {
                            if (isMiniMode) {
                                scope.launch {
                                    pipHorizOffset.animateTo(0f, animationSpec = spatialSpring)
                                    expansion.animateTo(1f, animationSpec = spatialSpring)
                                    onExpand()
                                }
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!isMiniMode) {
                                if (offset.x < size.width / 2f) seekBySeconds(-10) else seekBySeconds(10)
                            }
                        }
                    )
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Native Hardware-Accelerated TextureView bound to ExoPlayer (renders cleanly in Expanded, Fullscreen & Floating PiP!)
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            exoPlayer.setVideoTextureView(this)
                        }
                    },
                    update = { tv ->
                        exoPlayer.setVideoTextureView(tv)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Show thumbnail artwork underneath until the first real video frame renders
                if (!hasRenderedFirstFrame) {
                    VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                }

                // Loading / Retry state
                if (state.isLoadingStream || isBuffering) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(if (isMiniMode) 24.dp else 36.dp)
                        )
                    }
                } else if (state.streamError != null && !isMiniMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .clickable { onRetryStream() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.streamError,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                // Floating PiP compact controls when minimized
                if (isMiniMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(30.dp)
                    ) {
                        Icon(
                            imageVector = VeloIcons.Close,
                            contentDescription = "Close mini-player",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(extendedColors.brandRed)
                        )
                    }
                } else {
                    // Expanded / Fullscreen YouTube-aligned controls overlay
                    val playButtonCorner by animateDpAsState(
                        targetValue = if (state.isPlaying) 14.dp else 28.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "playMorphCorner"
                    )
                    val elapsedSec = (progress.coerceIn(0f, 1f) * video.durationSec).toInt()

                    AnimatedVisibility(
                        visible = controlsVisible && e > 0.7f,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.58f),
                                            Color.Black.copy(alpha = 0.18f),
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        ) {
                            // Top row: Minimize left; Cast, CC, Quality right
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (state.isFullscreen) onSetFullscreen(false) else onMinimize()
                                    }
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.KeyboardArrowDown,
                                        contentDescription = if (state.isFullscreen) "Exit fullscreen" else "Minimize player",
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
                                        imageVector = if (state.captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                                        contentDescription = if (state.captionsEnabled) "Turn off captions" else "Turn on captions",
                                        tint = if (state.captionsEnabled) MaterialTheme.colorScheme.primary else Color.White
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

                            // Center transport: -10s, Morphing M3E Play/Pause squircle, +10s
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { seekBySeconds(-10) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.Black.copy(alpha = 0.45f),
                                        contentColor = Color.White
                                    ),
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
                                            imageVector = if (state.isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = { seekBySeconds(10) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.Black.copy(alpha = 0.45f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.Forward10,
                                        contentDescription = "Forward 10 seconds"
                                    )
                                }
                            }

                            // Bottom row: M3E wavy scrubber + SponsorBlock bar + Time + Fullscreen
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .semantics {
                                            progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                                            setProgress { targetValue ->
                                                seekToFraction(targetValue.coerceIn(0f, 1f))
                                                true
                                            }
                                        }
                                        .pointerInput(video.id) {
                                            detectTapGestures { offset ->
                                                if (size.width > 0) {
                                                    seekToFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                                                }
                                            }
                                        }
                                        .pointerInput(video.id) {
                                            detectHorizontalDragGestures { change, _ ->
                                                change.consume()
                                                if (size.width > 0) {
                                                    seekToFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    LinearWavyProgressIndicator(
                                        progress = { progress.coerceIn(0f, 1f) },
                                        amplitude = { if (state.isPlaying) 1f else 0f },
                                        color = extendedColors.brandRed,
                                        trackColor = Color.White.copy(alpha = 0.28f),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    val segment = video.sponsorSegment
                                    if (state.settings.sponsorBlockAutoSkip && segment != null) {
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
                                        onClick = { onSetFullscreen(!state.isFullscreen) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                                            contentDescription = if (state.isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Comments ModalBottomSheet
        if (showCommentsSheet) {
            val comments = state.commentsByVideoId[video.id].orEmpty()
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
