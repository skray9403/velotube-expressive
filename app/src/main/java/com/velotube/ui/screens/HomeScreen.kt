package com.velotube.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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
    var menuExpanded by remember { mutableStateOf(false) }
    var showFilterSubmenu by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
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
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "No videos match ${state.activeFilter.label}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Open the 3-dot menu to switch filters.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

        // Sleek floating 3-dot menu button (zero top bar, zero status-bar overlap)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xD916161A),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
            ) {
                IconButton(
                    onClick = {
                        showFilterSubmenu = false
                        menuExpanded = true
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .tactilePress(0.88f)
                ) {
                    Icon(
                        imageVector = VeloIcons.MoreVert,
                        contentDescription = "Feed menu",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = {
                    menuExpanded = false
                    showFilterSubmenu = false
                },
                shape = RoundedCornerShape(20.dp),
                containerColor = Color(0xFF1B1C20),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
            ) {
                AnimatedContent(
                    targetState = showFilterSubmenu,
                    transitionSpec = {
                        val anim = if (targetState) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                        anim using SizeTransform(clip = false)
                    },
                    modifier = Modifier.widthIn(min = 216.dp, max = 260.dp),
                    label = "homeFloatingMenu"
                ) { isFilterPage ->
                    if (!isFilterPage) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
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
                                label = "Refresh feed",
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
                                modifier = Modifier.padding(vertical = 4.dp)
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
                    } else {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFilterSubmenu = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = VeloIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Feed filter",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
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
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) Color(0xFFFF3B30) else Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = VeloIcons.Check,
                                            contentDescription = "Selected",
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
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f)
            )
            Spacer(Modifier.width(4.dp))
        }
        if (showChevron) {
            Icon(
                imageVector = VeloIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
