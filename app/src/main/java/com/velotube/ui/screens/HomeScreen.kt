package com.velotube.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.velotube.model.FeedFilter
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ContinueWatchingCard
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.SubscriptionVideoCard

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
    modifier: Modifier = Modifier
) {
    val continueWatching = remember(state.visibleVideos) { state.continueWatchingVideos() }
    val subscriptions = remember(state.visibleVideos, state.activeFilter) { state.filteredSubscriptions() }

    PullToRefreshBox(
        isRefreshing = state.isSyncing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 132.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Sleek top filter pills immediately accessible under the header
            item(key = "filter_chips_bar") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FeedFilter.entries, key = { it.name }) { filter ->
                        val selected = state.activeFilter == filter
                        ExpressiveTogglePill(
                            checked = selected,
                            onCheckedChange = { onSelectFilter(filter) },
                            containerColor = Color(0xFF19191F),
                            contentColor = Color(0xFFD1D1DB),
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

            // 2. Main editorial video feed
            if (subscriptions.isEmpty()) {
                item(key = "subscriptions_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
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
                // Lead with the first hero video immediately so the top of the screen pops!
                val leadVideo = subscriptions.first()
                item(key = "sub_${leadVideo.id}", contentType = "video_card") {
                    SubscriptionVideoCard(
                        video = leadVideo,
                        channel = state.channelFor(leadVideo.channelId),
                        progress = state.progressFor(leadVideo.id),
                        showSponsorBadge = state.settings.sponsorBlockAutoSkip,
                        onVideoClick = { onOpenVideo(leadVideo.id) },
                        onChannelClick = { onOpenChannel(leadVideo.channelId) },
                        onMenuClick = { onOpenVideoMenu(leadVideo.id) },
                        modifier = Modifier.animateItem().padding(horizontal = 12.dp)
                    )
                }

                // Compact Continue Watching shelf tucked naturally after the lead video
                if (continueWatching.isNotEmpty() && state.activeFilter == FeedFilter.ALL) {
                    item(key = "continue_watching_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = "Continue watching",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(continueWatching, key = { "cw_${it.id}" }) { video ->
                                    ContinueWatchingCard(
                                        video = video,
                                        channel = state.channelFor(video.channelId),
                                        progress = state.progressFor(video.id),
                                        onClick = { onOpenVideo(video.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Remaining feed videos
                items(
                    items = subscriptions.drop(1),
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
                        modifier = Modifier.animateItem().padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}
