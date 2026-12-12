package com.velotube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.velotube.model.FeedFilter
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.ProfileAvatarBadge
import com.velotube.ui.components.SubscriptionVideoCard
import com.velotube.ui.components.VeloIcons
import com.velotube.ui.components.tactilePress
import com.velotube.ui.theme.LocalVeloTubeColors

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
    val extendedColors = LocalVeloTubeColors.current
    val density = LocalDensity.current

    // 1:1 finger-tracked YouTube-style scroll-away header (46.dp brand row + 44.dp chip bar = 90.dp)
    val headerTotalDp = 90.dp
    val headerHeightPx = remember(density) { with(density) { headerTotalDp.toPx() } }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    val scrollAwayConnection = remember(headerHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val next = (headerOffsetPx + delta).coerceIn(-headerHeightPx, 0f)
                headerOffsetPx = next
                return Offset.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .nestedScroll(scrollAwayConnection)
    ) {
        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = headerTotalDp,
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
                                    text = "Switch filters to see all uploads.",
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

        // Floating 1:1 scroll-away slim header (zero persistent top bar!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerTotalDp)
                .graphicsLayer {
                    translationY = headerOffsetPx
                }
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(start = 14.dp, end = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(extendedColors.brandRed, extendedColors.brandCoral)
                            )
                        )
                        .border(0.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = VeloIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "VeloTube",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onCastClick,
                    modifier = Modifier.size(38.dp).tactilePress(0.88f)
                ) {
                    Icon(
                        imageVector = VeloIcons.Cast,
                        contentDescription = "Cast",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.size(38.dp).tactilePress(0.88f)
                ) {
                    Icon(
                        imageVector = VeloIcons.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                ProfileAvatarBadge(
                    initials = "SR",
                    onClick = onOpenSettings
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(FeedFilter.entries, key = { it.name }) { filter ->
                    val selected = state.activeFilter == filter
                    ExpressiveTogglePill(
                        checked = selected,
                        onCheckedChange = { onSelectFilter(filter) },
                        containerColor = Color(0xFF222226),
                        contentColor = Color(0xFFE5E5EC),
                        checkedContainerColor = Color(0xFFF5F5F7),
                        checkedContentColor = Color(0xFF09090B)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
