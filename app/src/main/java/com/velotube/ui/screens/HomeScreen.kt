package com.velotube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.velotube.model.FeedFilter
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.SubscriptionVideoCard
import com.velotube.ui.components.VeloIcons
import com.velotube.ui.components.tactilePress

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    state: VeloTubeUiState,
    bottomPadding: PaddingValues,
    onSelectFilter: (FeedFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenVideoMenu: (String) -> Unit,
    onCastClick: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val subscriptions = remember(state.visibleVideos, state.activeFilter) { state.filteredSubscriptions() }
    val density = LocalDensity.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showFilterSubmenu by remember { mutableStateOf(false) }
    var menuButtonVisible by remember { mutableStateOf(true) }

    val scrollHideConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) {
                    menuButtonVisible = false
                } else if (available.y > 8f) {
                    menuButtonVisible = true
                }
                return Offset.Zero
            }
        }
    }

    val buttonAlpha by animateFloatAsState(
        targetValue = if (menuButtonVisible || menuExpanded) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "homeMenuBtnAlpha"
    )
    val buttonShiftPx by animateFloatAsState(
        targetValue = if (menuButtonVisible || menuExpanded) 0f else with(density) { -32.dp.toPx() },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "homeMenuBtnShift"
    )

    // True edge-to-edge feed bleeding seamlessly behind transparent status bar
    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollHideConnection)
    ) {
        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 0.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 116.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (subscriptions.isEmpty()) {
                    item(key = "subscriptions_empty") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (state.activeFilter == FeedFilter.ALL) {
                                        "No videos loaded yet"
                                    } else {
                                        "No videos match ${state.activeFilter.label}"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (state.activeFilter == FeedFilter.ALL) {
                                            onRefresh()
                                        } else {
                                            onSelectFilter(FeedFilter.ALL)
                                        }
                                    }
                                ) {
                                    Text(
                                        if (state.activeFilter == FeedFilter.ALL) "Refresh feed" else "Show all videos"
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = subscriptions,
                        key = { "sub_${it.id}" },
                        contentType = { "video_card" }
                    ) { video ->
                        SubscriptionVideoCard(
                            video = video,
                            channel = state.channelFor(video.channelId),
                            progress = state.progressFor(video.id),
                            showSponsorBadge = state.settings.sponsorBlockAutoSkip,
                            onVideoClick = { onOpenVideo(video.id) },
                            onChannelClick = { onOpenChannel(video.channelId) },
                            onMenuClick = { onOpenVideoMenu(video.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Twine-style soft top status-bar scrim (zero hard black bar, icons stay crisp over video thumbnails)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x96000000), Color(0x28000000), Color.Transparent)
                    )
                )
        )

        // Scroll-hiding floating 3-dot menu button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 6.dp, end = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xCC16161A),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.graphicsLayer {
                    alpha = buttonAlpha
                    translationY = buttonShiftPx
                }
            ) {
                IconButton(
                    onClick = {
                        if (menuButtonVisible || menuExpanded) {
                            showFilterSubmenu = false
                            menuExpanded = true
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .tactilePress(0.88f)
                ) {
                    Icon(
                        imageVector = VeloIcons.MoreVert,
                        contentDescription = "Feed menu",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (menuExpanded) {
                val dimAlpha by animateFloatAsState(
                    targetValue = if (showFilterSubmenu) 0.34f else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "homeMenuDim"
                )
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(0, with(density) { 44.dp.roundToPx() }),
                    onDismissRequest = {
                        menuExpanded = false
                        showFilterSubmenu = false
                    },
                    properties = PopupProperties(focusable = true)
                ) {
                    Box(modifier = Modifier.width(228.dp)) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFF1B1C20),
                            shadowElevation = 14.dp,
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(vertical = 6.dp)
                                    .graphicsLayer { alpha = dimAlpha }
                            ) {
                                HomeContextMenuRow(
                                    icon = VeloIcons.Tune,
                                    label = "Filter",
                                    trailingValue = state.activeFilter.label,
                                    showChevron = true,
                                    onClick = { showFilterSubmenu = true }
                                )
                                HomeContextMenuRow(
                                    icon = VeloIcons.Search,
                                    label = "Search",
                                    onClick = {
                                        menuExpanded = false
                                        onOpenSearch()
                                    }
                                )
                                HomeContextMenuRow(
                                    icon = VeloIcons.Sync,
                                    label = "Refresh",
                                    onClick = {
                                        menuExpanded = false
                                        onRefresh()
                                    }
                                )
                                HomeContextMenuRow(
                                    icon = VeloIcons.Cast,
                                    label = "Cast",
                                    onClick = {
                                        menuExpanded = false
                                        onCastClick()
                                    }
                                )
                                HorizontalDivider(
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                                HomeContextMenuRow(
                                    icon = VeloIcons.Settings,
                                    label = "Settings",
                                    onClick = {
                                        menuExpanded = false
                                        onOpenSettings()
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showFilterSubmenu,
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
                                .padding(top = 46.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFF25262B),
                                shadowElevation = 20.dp,
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showFilterSubmenu = false }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = VeloIcons.Tune,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Filter",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = VeloIcons.KeyboardArrowDown,
                                            contentDescription = "Collapse",
                                            tint = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    FeedFilter.entries.forEach { filter ->
                                        val selected = state.activeFilter == filter
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSelectFilter(filter)
                                                    menuExpanded = false
                                                    showFilterSubmenu = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = filter.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = VeloIcons.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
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
}

@Composable
private fun HomeContextMenuRow(
    icon: ImageVector,
    label: String,
    trailingValue: String? = null,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.width(8.dp))
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (showChevron) {
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = VeloIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.58f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
