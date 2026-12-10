package com.velotube.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.velotube.model.VeloTubeSettings
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ChannelAvatar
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
            bottom = bottomPadding.calculateBottomPadding() + 96.dp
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
                    ChannelAvatar(channel = channel, size = 54.dp)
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
                    ToggleButton(
                        checked = isSubscribed,
                        onCheckedChange = { onToggleSubscribe(channel.id) },
                        shapes = ToggleButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = MaterialTheme.shapes.small,
                            checkedShape = CircleShape
                        ),
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            checkedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            checkedContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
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
                onChannelClick = {},
                onMenuClick = { onOpenVideoMenu(video.id) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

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
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    ProfileAvatarBadge(initials = "SR", onClick = {})
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Google Account",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "InnerTube OAuth active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item(key = "account_playback_group") {
            SettingsGroupCard(title = "Account & playback") {
                SettingToggleRow(
                    title = "Live subscription sync",
                    checked = settings.liveSubscriptionSync,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(liveSubscriptionSync = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    title = "Watch history sync",
                    checked = settings.watchHistorySync,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(watchHistorySync = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    title = "SponsorBlock auto-skip",
                    supportingText = "Skips sponsor segments automatically",
                    checked = settings.sponsorBlockAutoSkip,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(sponsorBlockAutoSkip = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    title = "Return YouTube Dislike",
                    supportingText = "Shows community dislike counts",
                    checked = settings.returnYouTubeDislike,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(returnYouTubeDislike = checked) }
                    }
                )
            }
        }

        item(key = "engine_group") {
            SettingsGroupCard(title = "Engine & performance") {
                SettingToggleRow(
                    title = "120 Hz pausable composition",
                    checked = settings.pausableComposition120Hz,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(pausableComposition120Hz = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    title = "HTTP/3 Cronet pre-warming",
                    supportingText = "Pre-connects streams for faster start",
                    checked = settings.http3CronetPrewarm,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(http3CronetPrewarm = checked) }
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    supportingText: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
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
            onCheckedChange = onCheckedChange
        )
    }
}
