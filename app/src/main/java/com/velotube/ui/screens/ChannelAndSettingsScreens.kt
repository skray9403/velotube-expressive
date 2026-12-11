package com.velotube.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.velotube.model.VeloTubeSettings
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.ProfileAvatarBadge
import com.velotube.ui.components.SubscriptionVideoCard

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelScreen(
    channelId: String,
    state: VeloTubeUiState,
    bottomPadding: PaddingValues,
    onToggleSubscribe: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenVideoMenu: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = state.channelFor(channelId)
    val uploads = state.visibleVideos.filter { it.channelId == channel.id }
    val isSubscribed = channel.id in state.subscribedChannelIds

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "channel_header") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    ChannelAvatar(channel = channel, size = 54.dp, onClick = null)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${channel.handle} · ${channel.subscriberCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
        }

        item(key = "latest_uploads_header") {
            Text(
                text = "Latest uploads",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        items(uploads, key = { "upload_${it.id}" }) { video ->
            SubscriptionVideoCard(
                video = video,
                channel = channel,
                progress = state.progressFor(video.id),
                showSponsorBadge = state.settings.sponsorBlockAutoSkip,
                onVideoClick = { onOpenVideo(video.id) },
                onChannelClick = null,
                onMenuClick = { onOpenVideoMenu(video.id) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

private enum class SegmentPosition { TOP, MIDDLE, BOTTOM, SINGLE }

@Composable
fun SettingsScreen(
    settings: VeloTubeSettings,
    bottomPadding: PaddingValues,
    onUpdateSettings: ((VeloTubeSettings) -> VeloTubeSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "account_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    ProfileAvatarBadge(initials = "SR", onClick = null)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Google Account",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Signed in · Syncing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item(key = "account_playback_group") {
            SettingsGroupSection(title = "Account & playback") {
                SegmentedToggleRow(
                    title = "Sync subscriptions automatically",
                    checked = settings.liveSubscriptionSync,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(liveSubscriptionSync = checked) }
                    },
                    position = SegmentPosition.TOP
                )
                SegmentedToggleRow(
                    title = "Sync watch history",
                    checked = settings.watchHistorySync,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(watchHistorySync = checked) }
                    },
                    position = SegmentPosition.MIDDLE
                )
                SegmentedToggleRow(
                    title = "Auto-skip sponsors",
                    checked = settings.sponsorBlockAutoSkip,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(sponsorBlockAutoSkip = checked) }
                    },
                    position = SegmentPosition.MIDDLE
                )
                SegmentedToggleRow(
                    title = "Show dislike counts",
                    checked = settings.returnYouTubeDislike,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(returnYouTubeDislike = checked) }
                    },
                    position = SegmentPosition.BOTTOM
                )
            }
        }

        item(key = "performance_group") {
            SettingsGroupSection(title = "Performance") {
                SegmentedToggleRow(
                    title = "Smooth 120 Hz scrolling",
                    checked = settings.pausableComposition120Hz,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(pausableComposition120Hz = checked) }
                    },
                    position = SegmentPosition.TOP
                )
                SegmentedToggleRow(
                    title = "Faster video startup",
                    supportingText = "Preload connections before playback",
                    checked = settings.http3CronetPrewarm,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(http3CronetPrewarm = checked) }
                    },
                    position = SegmentPosition.BOTTOM
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            content()
        }
    }
}

@Composable
private fun SegmentedToggleRow(
    title: String,
    supportingText: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: SegmentPosition
) {
    val shape = when (position) {
        SegmentPosition.TOP -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        SegmentPosition.MIDDLE -> RoundedCornerShape(4.dp)
        SegmentPosition.BOTTOM -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        SegmentPosition.SINGLE -> RoundedCornerShape(24.dp)
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (supportingText != null) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        }
    }
}
