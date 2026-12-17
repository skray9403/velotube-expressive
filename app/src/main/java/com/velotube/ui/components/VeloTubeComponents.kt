package com.velotube.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.velotube.data.ThumbnailCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.animation.core.spring
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.velotube.model.Channel
import com.velotube.model.Playlist
import com.velotube.model.VeloTubeRoute
import com.velotube.model.Video
import com.velotube.ui.theme.LocalVeloTubeColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VeloTubeTopBar(
    route: VeloTubeRoute,
    isSyncing: Boolean,
    lastSyncedLabel: String,
    searchQuery: String,
    captionsEnabled: Boolean,
    channelTitle: String?,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleCaptions: () -> Unit,
    onCastClick: () -> Unit
) {
    val extendedColors = LocalVeloTubeColors.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        ),
        navigationIcon = {
            if (route is VeloTubeRoute.ChannelDetail || route is VeloTubeRoute.Settings) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = VeloIcons.ArrowBack,
                        contentDescription = "Navigate back"
                    )
                }
            }
        },
        title = {
            when (route) {
                is VeloTubeRoute.Home -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(extendedColors.brandRed, extendedColors.brandCoral)
                                    )
                                )
                                .border(0.75.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = VeloIcons.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "VeloTube",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1
                        )
                    }
                }
                is VeloTubeRoute.Library -> {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                }
                is VeloTubeRoute.Search -> {
                    SearchPillField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                    )
                }
                is VeloTubeRoute.Watch -> {
                    Text(
                        text = "Now playing",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                }
                is VeloTubeRoute.ChannelDetail -> {
                    Text(
                        text = channelTitle ?: "Channel",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is VeloTubeRoute.Settings -> {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                }
            }
        },
        actions = {
            when (route) {
                is VeloTubeRoute.Home -> {
                    IconButton(onClick = onCastClick) {
                        Icon(
                            imageVector = VeloIcons.Cast,
                            contentDescription = "Cast"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    ProfileAvatarBadge(
                        initials = "SR",
                        onClick = onOpenSettings,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                is VeloTubeRoute.Library -> {
                    ProfileAvatarBadge(
                        initials = "SR",
                        onClick = onOpenSettings,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                is VeloTubeRoute.ChannelDetail -> Unit
                is VeloTubeRoute.Watch -> {
                    IconButton(onClick = onToggleCaptions) {
                        Icon(
                            imageVector = if (captionsEnabled) {
                                VeloIcons.ClosedCaption
                            } else {
                                VeloIcons.ClosedCaptionOff
                            },
                            contentDescription = if (captionsEnabled) "Turn off captions" else "Turn on captions",
                            tint = if (captionsEnabled) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(onClick = onCastClick) {
                        Icon(
                            imageVector = VeloIcons.Cast,
                            contentDescription = "Cast video"
                        )
                    }
                }
                is VeloTubeRoute.Search, is VeloTubeRoute.Settings -> Unit
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SyncStatusPill(
    isSyncing: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val containerColor by animateColorAsState(
        targetValue = if (isSyncing) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "syncPillColor"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.semantics {
            contentDescription = if (isSyncing) "Syncing library" else "Sync library now"
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (isSyncing) {
                LoadingIndicator(
                    modifier = Modifier.size(14.dp),
                    color = extendedColors.syncEmerald
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(extendedColors.syncEmerald)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ProfileAvatarBadge(
    initials: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Open settings" }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(extendedColors.syncEmerald)
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
        )
    }
}

@Composable
private fun SearchPillField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(42.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = VeloIcons.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search YouTube & library",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = VeloIcons.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private object ChannelAvatarResolver {
    private val resolvedUrls = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val ogImageRegex = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"")

    suspend fun resolveUrl(channelId: String, explicitUrl: String?): String? {
        if (!explicitUrl.isNullOrBlank()) return explicitUrl
        resolvedUrls[channelId]?.let { return it.ifBlank { null } }
        if (!channelId.startsWith("UC")) return null
        val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val req = okhttp3.Request.Builder()
                    .url("https://www.youtube.com/channel/$channelId")
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 15; Pixel 8a) AppleWebKit/537.36")
                    .get()
                    .build()
                com.velotube.data.NewPipeEngine.sharedOkHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    val html = resp.body?.string().orEmpty()
                    ogImageRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
                }
            }.getOrDefault("")
        }
        resolvedUrls[channelId] = found
        return found.ifBlank { null }
    }
}

@Composable
fun ChannelAvatar(
    channel: Channel,
    size: Dp = 36.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var avatarBitmap by remember(channel.id, channel.avatarUrl) {
        mutableStateOf<ImageBitmap?>(channel.avatarUrl?.let { ThumbnailCache.get(it) })
    }
    LaunchedEffect(channel.id, channel.avatarUrl) {
        if (avatarBitmap == null) {
            val url = ChannelAvatarResolver.resolveUrl(channel.id, channel.avatarUrl)
            if (!url.isNullOrBlank()) {
                avatarBitmap = ThumbnailCache.load(url)
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(channel.accentColor.copy(alpha = 0.85f))
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Open ${channel.name}" }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val loaded = avatarBitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = channel.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = channel.initials,
                style = if (size >= 48.dp) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = Color.White
            )
        }
    }
}

@Composable
fun VideoThumbnailArtwork(
    video: Video,
    modifier: Modifier = Modifier
) {
    val url = video.thumbnailUrl
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(url?.let { ThumbnailCache.get(it) }) }
    LaunchedEffect(url) {
        if (url != null && bitmap == null) {
            bitmap = ThumbnailCache.load(url)
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        val loaded = bitmap
        val imageAlpha by animateFloatAsState(
            targetValue = if (loaded != null) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "thumbFade"
        )
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = imageAlpha }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContinueWatchingCard(
    video: Video,
    channel: Channel,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val cwInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = cwInteraction,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.width(236.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, extendedColors.onDarkScrim)
                            )
                        )
                )
                Surface(
                    color = extendedColors.onDarkScrim,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${video.remainingMinutes(progress)}m left",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                LinearWavyProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    amplitude = { 0f },
                    color = extendedColors.brandRed,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp)
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WatchLaterCard(
    video: Video,
    channel: Channel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val wlInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = wlInteraction,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .width(192.dp)
            .expressivePressScale(wlInteraction, 0.96f)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                Surface(
                    color = extendedColors.onDarkScrim,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                ) {
                    Text(
                        text = video.durationFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubscriptionVideoCard(
    video: Video,
    channel: Channel,
    progress: Float,
    showSponsorBadge: Boolean,
    onVideoClick: () -> Unit,
    onChannelClick: (() -> Unit)? = null,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val haptics = LocalHapticFeedback.current
    val thumbShape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onVideoClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMenuClick()
                }
            )
            .padding(horizontal = 16.dp)
    ) {
        // Monolith Matte 16:9 thumbnail — crisp 12dp radius + 1dp hairline border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, thumbShape)
        ) {
            VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())

            if (video.is4kHdr) {
                Surface(
                    color = Color(0xD909090B),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "4K",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            if (video.durationSec > 0) {
                Surface(
                    color = Color(0xD909090B),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = video.durationFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (progress > 0.02f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(extendedColors.brandRed)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 2.dp)
        ) {
            ChannelAvatar(
                channel = channel,
                size = 34.dp,
                onClick = onChannelClick
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${channel.name} · ${video.viewsLabel} · ${video.ageLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = VeloIcons.MoreVert,
                    contentDescription = "More options for ${video.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingMiniPlayer(
    visible: Boolean,
    video: Video?,
    channel: Channel?,
    isPlaying: Boolean,
    onOpenWatch: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && video != null && channel != null,
        enter = slideInVertically(
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            initialOffsetY = { it }
        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = slideOutVertically(
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            targetOffsetY = { it }
        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        modifier = modifier
    ) {
        if (video != null && channel != null) {
            Surface(
                onClick = onOpenWatch,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 6.dp)
                ) {
                    VideoThumbnailArtwork(
                        video = video,
                        modifier = Modifier
                            .width(68.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            imageVector = if (isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = VeloIcons.Close,
                            contentDescription = "Dismiss mini-player"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LayeredVideoContextMenu(
    video: Video?,
    isInWatchLater: Boolean,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNextInQueue: () -> Unit = {},
    onPlayLastInQueue: () -> Unit = {},
    onToggleWatchLater: () -> Unit,
    onTogglePlaylist: (String) -> Unit,
    showGoToChannel: Boolean = true,
    onGoToChannel: () -> Unit,
    onCopyLink: () -> Unit,
    onNotInterested: () -> Unit
) {
    var showPlaylistsSubmenu by remember(video?.id) { mutableStateOf(false) }

    AnimatedVisibility(
        visible = video != null,
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
    ) {
        if (video != null) {
            val contentDimAlpha by animateFloatAsState(
                targetValue = if (showPlaylistsSubmenu) 0.34f else 1f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "parentContentDim"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (showPlaylistsSubmenu) showPlaylistsSubmenu = false else onDismiss()
                        }
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                // ChatGPT-style stacked card container: solid parent card stays behind; elevated sub-card overlaps lower half
                Box(
                    modifier = Modifier
                        .width(238.dp)
                        .padding(end = 14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1B1C20),
                        shadowElevation = 14.dp,
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .graphicsLayer { alpha = contentDimAlpha }
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.56f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            ContextMenuRow(
                                icon = VeloIcons.PlayArrow,
                                label = "Play next in queue",
                                onClick = {
                                    onPlayNextInQueue()
                                    onDismiss()
                                }
                            )
                            ContextMenuRow(
                                icon = VeloIcons.PlaylistAdd,
                                label = "Play last in queue",
                                onClick = {
                                    onPlayLastInQueue()
                                    onDismiss()
                                }
                            )
                            ContextMenuRow(
                                icon = VeloIcons.Schedule,
                                label = if (isInWatchLater) "Remove from Watch later" else "Save to Watch later",
                                onClick = {
                                    onToggleWatchLater()
                                    onDismiss()
                                }
                            )
                            ContextMenuRow(
                                icon = VeloIcons.PlaylistAdd,
                                label = "Add to playlist",
                                trailingIcon = VeloIcons.ChevronRight,
                                onClick = { showPlaylistsSubmenu = true }
                            )
                            if (showGoToChannel) {
                                ContextMenuRow(
                                    icon = VeloIcons.Person,
                                    label = "Go to channel",
                                    onClick = {
                                        onDismiss()
                                        onGoToChannel()
                                    }
                                )
                            }
                            ContextMenuRow(
                                icon = VeloIcons.ContentCopy,
                                label = "Copy link",
                                onClick = {
                                    onCopyLink()
                                    onDismiss()
                                }
                            )
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            ContextMenuRow(
                                icon = VeloIcons.NotInterested,
                                label = "Not interested",
                                contentColor = Color(0xFFFF3B30),
                                onClick = onNotInterested
                            )
                        }
                    }

                    // Elevated sub-menu card overlapping lower section of parent card (ChatGPT style)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showPlaylistsSubmenu,
                        enter = scaleIn(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            initialScale = 0.94f
                        ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = scaleOut(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            targetScale = 0.94f
                        ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(top = 86.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF25262B),
                            shadowElevation = 22.dp,
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showPlaylistsSubmenu = false }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.PlaylistAdd,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Add to playlist",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = VeloIcons.KeyboardArrowDown,
                                        contentDescription = "Collapse",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                playlists.forEach { playlist ->
                                    val saved = video.id in playlist.videoIds
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onTogglePlaylist(playlist.id)
                                                showPlaylistsSubmenu = false
                                                onDismiss()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (saved) Color(0xFFFF3B30) else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (saved) {
                                            Icon(
                                                imageVector = VeloIcons.Check,
                                                contentDescription = "Saved",
                                                tint = Color(0xFFFF3B30),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTogglePill(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    checkedContainerColor: Color = MaterialTheme.colorScheme.primary,
    checkedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (checked) checkedContainerColor else containerColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (checked) checkedContentColor else contentColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillFg"
    )
    val corner by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 10.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.98f, stiffness = 2100f),
        label = "pillCorner"
    )
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(corner),
        color = bg,
        contentColor = fg,
        modifier = modifier
            .height(32.dp)
            .tactilePress(0.95f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
            content = content
        )
    }
}

@Composable
fun VeloTubeBottomNavBar(
    currentRoute: VeloTubeRoute,
    visible: Boolean,
    onSelectTab: (VeloTubeRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val haptics = LocalHapticFeedback.current
    val tabs = remember {
        listOf(
            Triple(VeloTubeRoute.Home, VeloIcons.Subscriptions, "Home"),
            Triple(VeloTubeRoute.Search, VeloIcons.Search, "Search"),
            Triple(VeloTubeRoute.Library, VeloIcons.VideoLibrary, "Library")
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 12.dp)
            ) {
                tabs.forEach { (route, icon, label) ->
                    val selected = when (route) {
                        is VeloTubeRoute.Home -> currentRoute is VeloTubeRoute.Home || currentRoute is VeloTubeRoute.Watch
                        is VeloTubeRoute.Search -> currentRoute is VeloTubeRoute.Search
                        is VeloTubeRoute.Library -> currentRoute is VeloTubeRoute.Library
                        else -> false
                    }
                    val contentColor = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Tab) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(route)
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(52.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.surfaceContainerHighest
                                    else Color.Transparent
                                )
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingPipMiniPlayer(
    visible: Boolean,
    video: Video?,
    channel: Channel?,
    progressProvider: () -> Float,
    isPlaying: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalVeloTubeColors.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    AnimatedVisibility(
        visible = visible && video != null && channel != null,
        enter = scaleIn(initialScale = 0.82f, animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = scaleOut(targetScale = 0.82f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        modifier = modifier
    ) {
        if (video != null && channel != null) {
            Surface(
                onClick = onExpand,
                shape = RoundedCornerShape(18.dp),
                color = Color.Black,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .width(204.dp)
                    .aspectRatio(16f / 9f)
                    .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                    .pointerInput(video.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(-560f, 160f))
                                    offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(-260f, 220f))
                                }
                            },
                            onDragEnd = {
                                scope.launch {
                                    when {
                                        offsetY.value < -120f -> {
                                            offsetX.snapTo(0f)
                                            offsetY.snapTo(0f)
                                            onExpand()
                                        }
                                        offsetY.value > 110f || offsetX.value > 110f -> {
                                            offsetX.snapTo(0f)
                                            offsetY.snapTo(0f)
                                            onDismiss()
                                        }
                                        else -> {
                                            // Snap horizontally to left or right edge, reset Y
                                            val snapX = if (offsetX.value < -220f) -420f else 0f
                                            launch { offsetX.animateTo(snapX, animationSpec = spatialSpring) }
                                            launch { offsetY.animateTo(0f, animationSpec = spatialSpring) }
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    launch { offsetX.animateTo(0f, animationSpec = spatialSpring) }
                                    launch { offsetY.animateTo(0f, animationSpec = spatialSpring) }
                                }
                            }
                        )
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.15f),
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )

                    // Top-right compact close button
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(40.dp)
                            .padding(2.dp)
                    ) {
                        Icon(
                            imageVector = VeloIcons.Close,
                            contentDescription = "Close mini-player",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Center compact Play/Pause button
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Bottom title + progress bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        LinearWavyProgressIndicator(
                            progress = { progressProvider().coerceIn(0f, 1f) },
                            amplitude = { 0f },
                            color = extendedColors.brandRed,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.tactilePress(pressedScale: Float = 0.94f): Modifier = this
