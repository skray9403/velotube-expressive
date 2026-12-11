package com.velotube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.model.VeloTubeUiState
import com.velotube.model.Video
import com.velotube.model.formatCount
import com.velotube.model.formatTime
import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velotube.ui.components.VeloIcons
import kotlinx.coroutines.flow.StateFlow
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.VideoThumbnailArtwork
import com.velotube.ui.theme.LocalVeloTubeColors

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
    val upNext = state.visibleVideos.filterNot { it.id == video.id }

    var commentDraft by remember(video.id) { mutableStateOf("") }
    var showCommentsSheet by rememberSaveable(video.id) { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
        ) {
            // Pinned edge-to-edge 16:9 player viewport
            PlayerSurface(
                video = video,
                progress = progress,
                isPlaying = state.isPlaying,
                captionsEnabled = state.captionsEnabled,
                showSponsorSegment = state.settings.sponsorBlockAutoSkip,
                isFullscreen = false,
                onMinimize = onMinimize,
                onToggleCaptions = onToggleCaptions,
                onCastClick = onCastClick,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBySeconds = onSeekBySeconds,
                onSeekToFraction = onSeekToFraction,
                onToggleFullscreen = { onSetFullscreen(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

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
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        // Single merged accessibility target for channel navigation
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

                item(key = "action_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                        item(key = "watch_later_chip") {
                            ExpressiveTogglePill(
                                checked = isInWatchLater,
                                onCheckedChange = { onToggleWatchLater(video.id) },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Icon(
                                    imageVector = if (isInWatchLater) VeloIcons.Bookmark else VeloIcons.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isInWatchLater) "Saved" else "Watch later",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        item(key = "playlist_chip") {
                            FilledTonalButton(
                                onClick = { onOpenPlaylistMenu(video.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = VeloIcons.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Save", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        item(key = "share_chip") {
                            FilledTonalButton(
                                onClick = { onShareVideo(video.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = VeloIcons.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Compact comments teaser card -> opens ModalBottomSheet while video stays pinned
                item(key = "comments_teaser") {
                    Surface(
                        onClick = { showCommentsSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Comments · ${comments.size}",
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

                item(key = "up_next_header") {
                    Text(
                        text = "Up next",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                items(upNext, key = { "next_${it.id}" }) { nextVideo ->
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

        if (showCommentsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCommentsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    comments.forEachIndexed { index, comment ->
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
                        if (index < comments.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = state.isFullscreen,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                PlayerSurface(
                    video = video,
                    progress = progress,
                    isPlaying = state.isPlaying,
                    captionsEnabled = state.captionsEnabled,
                    showSponsorSegment = state.settings.sponsorBlockAutoSkip,
                    isFullscreen = true,
                    onMinimize = { onSetFullscreen(false) },
                    onToggleCaptions = onToggleCaptions,
                    onCastClick = onCastClick,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekBySeconds = onSeekBySeconds,
                    onSeekToFraction = onSeekToFraction,
                    onToggleFullscreen = { onSetFullscreen(false) },
                    modifier = Modifier.fillMaxSize()
                )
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
                    modifier = Modifier.fillMaxSize()
                )
                // Compact top overlay for Minimize, Captions, Cast, Fullscreen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = onMinimize) {
                        Icon(
                            imageVector = VeloIcons.KeyboardArrowDown,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Minimize player",
                            tint = Color.White
                        )
                    }
                    Surface(
                        color = extendedColors.onDarkScrim,
                        shape = CircleShape
                    ) {
                        Text(
                            text = video.qualityBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onToggleCaptions) {
                        Icon(
                            imageVector = if (captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                            contentDescription = if (captionsEnabled) "Turn off captions" else "Turn on captions",
                            tint = if (captionsEnabled) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(onClick = onCastClick) {
                        Icon(
                            imageVector = VeloIcons.Cast,
                            contentDescription = "Cast video",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onToggleFullscreen) {
                        Icon(
                            imageVector = if (isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
            return@Surface
        }
        Box(modifier = Modifier.fillMaxSize()) {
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

            // Consolidated top overlay: Minimize chevron, Quality badge, Captions, Cast, Fullscreen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(
                        imageVector = VeloIcons.KeyboardArrowDown,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Minimize player",
                        tint = Color.White
                    )
                }
                Surface(
                    color = extendedColors.onDarkScrim,
                    shape = CircleShape
                ) {
                    Text(
                        text = video.qualityBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleCaptions) {
                    Icon(
                        imageVector = if (captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                        contentDescription = if (captionsEnabled) "Turn off captions" else "Turn on captions",
                        tint = if (captionsEnabled) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = onCastClick) {
                    Icon(
                        imageVector = VeloIcons.Cast,
                        contentDescription = "Cast video",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onToggleFullscreen) {
                    Icon(
                        imageVector = if (isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                        tint = Color.White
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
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
                        .height(28.dp)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(elapsedSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                    Text(
                        text = video.durationFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbedPlayer(
    videoId: String,
    captionsEnabled: Boolean,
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
                host: 'https://www.youtube-nocookie.com',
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
                    // Fallback to mobile web player if embed is blocked (101/150/152/153)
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
            WebView(context).apply {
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
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                tag = embedKey
                loadDataWithBaseURL("$appOrigin/", iframeHtml, "text/html", "utf-8", null)
            }
        },
        update = { webView ->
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
