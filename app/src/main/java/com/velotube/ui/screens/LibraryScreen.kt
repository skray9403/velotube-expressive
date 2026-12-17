package com.velotube.ui.screens

import com.velotube.ui.components.VeloIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ContinueWatchingCard
import com.velotube.ui.components.VideoThumbnailArtwork

private enum class LibraryBucket(val title: String) {
    WATCH_LATER("Watch later"),
    LIKED("Liked videos"),
    HISTORY("Watch history"),
    SUBSCRIPTIONS("Subscriptions")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryScreen(
    state: VeloTubeUiState,
    bottomPadding: PaddingValues,
    onSyncNow: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val recentHistory = remember(state.visibleVideos, state.progressByVideoId) {
        state.visibleVideos.filter { state.progressFor(it.id) > 0f }
    }
    val likedVideos = remember(state.visibleVideos, state.likedIds) {
        state.visibleVideos.filter { it.id in state.likedIds }
    }
    val watchLaterVideos = remember(state.visibleVideos, state.watchLaterIds) {
        state.watchLaterVideos()
    }
    val subscribedChannels = remember(state.channels, state.subscribedChannelIds) {
        state.channels.filter { it.id in state.subscribedChannelIds }
    }

    var selectedBucket by rememberSaveable { mutableStateOf<LibraryBucket?>(null) }

    PullToRefreshBox(
        isRefreshing = state.isSyncing,
        onRefresh = onSyncNow,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            if (recentHistory.isNotEmpty()) {
                item(key = "continue_watching", contentType = "continue_watching") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Continue watching",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = recentHistory,
                                key = { "cw_${it.id}" },
                                contentType = { "cw_card" }
                            ) { video ->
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

            // Monolith Matte typographic list rows (replaces uniform 2x2 stat boxes)
            item(key = "library_rows", contentType = "library_rows") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column {
                        LibraryCollectionRow(
                            icon = VeloIcons.Bookmark,
                            label = "Watch later",
                            count = watchLaterVideos.size,
                            onClick = { selectedBucket = LibraryBucket.WATCH_LATER }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LibraryCollectionRow(
                            icon = VeloIcons.ThumbUp,
                            label = "Liked videos",
                            count = likedVideos.size,
                            onClick = { selectedBucket = LibraryBucket.LIKED }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LibraryCollectionRow(
                            icon = VeloIcons.VideoLibrary,
                            label = "Watch history",
                            count = recentHistory.size,
                            onClick = { selectedBucket = LibraryBucket.HISTORY }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LibraryCollectionRow(
                            icon = VeloIcons.Subscriptions,
                            label = "Subscriptions",
                            count = subscribedChannels.size,
                            onClick = { selectedBucket = LibraryBucket.SUBSCRIPTIONS }
                        )
                    }
                }
            }

            if (state.channels.isNotEmpty()) {
                item(key = "subscribed_channels", contentType = "channels_row") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Channels",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(state.channels, key = { it.id }, contentType = { "channel_tile" }) { channel ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenChannel(channel.id) }
                                        .semantics(mergeDescendants = true) {}
                                        .padding(vertical = 4.dp)
                                ) {
                                    ChannelAvatar(channel = channel, size = 50.dp, onClick = null)
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.playlists.isNotEmpty()) {
                item(key = "playlists", contentType = "playlists_card") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Playlists",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                state.playlists.forEachIndexed { index, playlist ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = playlist.videoIds.isNotEmpty()) {
                                                playlist.videoIds.firstOrNull()?.let(onOpenVideo)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = playlist.name,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            val count = playlist.videoIds.size
                                            Text(
                                                text = if (count == 1) "1 video" else "$count videos",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalIconButton(
                                            onClick = { playlist.videoIds.firstOrNull()?.let(onOpenVideo) },
                                            enabled = playlist.videoIds.isNotEmpty()
                                        ) {
                                            Icon(
                                                imageVector = VeloIcons.PlayArrow,
                                                contentDescription = "Play ${playlist.name}"
                                            )
                                        }
                                    }
                                    if (index < state.playlists.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp)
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

    selectedBucket?.let { bucket ->
        ModalBottomSheet(onDismissRequest = { selectedBucket = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(text = bucket.title, style = MaterialTheme.typography.titleLarge)
                if (bucket == LibraryBucket.SUBSCRIPTIONS) {
                    subscribedChannels.forEach { channel ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedBucket = null
                                    onOpenChannel(channel.id)
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            ChannelAvatar(channel = channel, size = 44.dp, onClick = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(channel.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    channel.subscriberCount,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    val bucketVideos = when (bucket) {
                        LibraryBucket.WATCH_LATER -> watchLaterVideos
                        LibraryBucket.LIKED -> likedVideos
                        LibraryBucket.HISTORY -> recentHistory
                        LibraryBucket.SUBSCRIPTIONS -> emptyList()
                    }
                    if (bucketVideos.isEmpty()) {
                        Text(
                            text = "Nothing saved here yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        bucketVideos.forEach { video ->
                            val channel = state.channelFor(video.channelId)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedBucket = null
                                        onOpenVideo(video.id)
                                    }
                                    .padding(vertical = 6.dp)
                            ) {
                                VideoThumbnailArtwork(
                                    video = video,
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${channel.name} · ${video.durationFormatted}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LibraryCollectionRow(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            imageVector = VeloIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}
