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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.model.VeloTubeUiState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.expressivePressScale
import com.velotube.ui.components.VideoThumbnailArtwork
import com.velotube.ui.components.WatchLaterCard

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
    val recentHistory = state.visibleVideos.filter { state.progressFor(it.id) > 0f }
    val likedVideos = state.visibleVideos.filter { it.id in state.likedIds }
    val watchLaterVideos = state.watchLaterVideos()
    val subscribedChannels = state.channels.filter { it.id in state.subscribedChannelIds }

    var selectedBucket by rememberSaveable { mutableStateOf<LibraryBucket?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "sync_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (state.isSyncing) "Syncing" else "Up to date",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Last synced just now",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onSyncNow,
                        enabled = !state.isSyncing
                    ) {
                        if (state.isSyncing) {
                            LoadingIndicator(modifier = Modifier.size(16.dp))
                        } else {
                            Icon(
                                imageVector = VeloIcons.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Sync")
                    }
                }
            }
        }

        item(key = "stats_grid") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LibraryStatCard(
                        label = "Watch later",
                        value = watchLaterVideos.size.toString(),
                        onClick = { selectedBucket = LibraryBucket.WATCH_LATER },
                        modifier = Modifier.weight(1f)
                    )
                    LibraryStatCard(
                        label = "Liked videos",
                        value = likedVideos.size.toString(),
                        onClick = { selectedBucket = LibraryBucket.LIKED },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LibraryStatCard(
                        label = "Watch history",
                        value = recentHistory.size.toString(),
                        onClick = { selectedBucket = LibraryBucket.HISTORY },
                        modifier = Modifier.weight(1f)
                    )
                    LibraryStatCard(
                        label = "Subscriptions",
                        value = subscribedChannels.size.toString(),
                        onClick = { selectedBucket = LibraryBucket.SUBSCRIPTIONS },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "subscribed_channels") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Subscribed channels",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.channels, key = { it.id }) { channel ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenChannel(channel.id) }
                                .semantics(mergeDescendants = true) {}
                                .padding(vertical = 4.dp)
                        ) {
                            ChannelAvatar(channel = channel, size = 54.dp, onClick = null)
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

        if (recentHistory.isNotEmpty()) {
            item(key = "recent_history") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Recent history",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentHistory, key = { "hist_${it.id}" }) { video ->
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

        item(key = "playlists") {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Your playlists",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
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
                                .clip(RoundedCornerShape(14.dp))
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
                                    .clip(RoundedCornerShape(14.dp))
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
                                        .clip(RoundedCornerShape(10.dp))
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
private fun LibraryStatCard(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .expressivePressScale(interaction, 0.96f)
            .semantics(mergeDescendants = true) {}
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
