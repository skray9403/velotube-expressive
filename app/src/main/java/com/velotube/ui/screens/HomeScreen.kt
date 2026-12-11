package com.velotube.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.velotube.ui.components.ExpressiveTogglePill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.velotube.model.FeedFilter
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ContinueWatchingCard
import com.velotube.ui.components.SubscriptionVideoCard
import com.velotube.ui.components.WatchLaterCard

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
    val watchLater = remember(state.visibleVideos, state.watchLaterIds) { state.watchLaterVideos() }
    val subscriptions = remember(state.visibleVideos, state.activeFilter) { state.filteredSubscriptions() }

    PullToRefreshBox(
        isRefreshing = state.isSyncing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (continueWatching.isNotEmpty()) {
            item(key = "continue_watching_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Continue watching",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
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

        if (watchLater.isNotEmpty()) {
            item(key = "watch_later_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Watch later",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(watchLater, key = { "wl_${it.id}" }) { video ->
                            WatchLaterCard(
                                video = video,
                                channel = state.channelFor(video.channelId),
                                onClick = { onOpenVideo(video.id) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "subscriptions_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FeedFilter.entries, key = { it.name }) { filter ->
                        val selected = state.activeFilter == filter
                        ExpressiveTogglePill(
                            checked = selected,
                            onCheckedChange = { onSelectFilter(filter) },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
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

        if (subscriptions.isEmpty()) {
            item(key = "subscriptions_empty") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
            items(subscriptions, key = { "sub_${it.id}" }, contentType = { "video_card" }) { video ->
                SubscriptionVideoCard(
                    video = video,
                    channel = state.channelFor(video.channelId),
                    progress = state.progressFor(video.id),
                    showSponsorBadge = state.settings.sponsorBlockAutoSkip,
                    onVideoClick = { onOpenVideo(video.id) },
                    onChannelClick = { onOpenChannel(video.channelId) },
                    onMenuClick = { onOpenVideoMenu(video.id) },
                    modifier = Modifier.animateItem().padding(horizontal = 16.dp)
                )
            }
        }
    }
    }
}
