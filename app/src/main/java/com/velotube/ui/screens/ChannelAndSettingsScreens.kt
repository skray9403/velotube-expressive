package com.velotube.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.velotube.data.SecurityGuards
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.velotube.model.VeloTubeSettings
import com.velotube.model.VideoCodecPreference
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.ExpressiveTogglePill
import com.velotube.ui.components.ProfileAvatarBadge
import com.velotube.ui.components.SubscriptionVideoCard
import com.velotube.ui.components.tactilePress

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

        items(uploads, key = { "upload_${it.id}" }, contentType = { "video_card" }) { video ->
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
    isYouTubePremiumSignedIn: Boolean,
    bottomPadding: PaddingValues,
    onUpdateSettings: ((VeloTubeSettings) -> VeloTubeSettings) -> Unit,
    onSetPremiumCookies: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPremiumWebView by remember { mutableStateOf(false) }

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
        item(key = "premium_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isYouTubePremiumSignedIn) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProfileAvatarBadge(initials = "YT", onClick = null)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "YouTube Premium · Enhanced bitrate",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isYouTubePremiumSignedIn) {
                                    "Signed in locally · 1080p Premium streams unlocked"
                                } else {
                                    "Sign in locally on-device to unlock 1080p Premium (Enhanced bitrate)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isYouTubePremiumSignedIn) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isYouTubePremiumSignedIn) {
                            OutlinedButton(
                                onClick = {
                                    CookieManager.getInstance().removeAllCookies(null)
                                    CookieManager.getInstance().flush()
                                    onSetPremiumCookies(null)
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Sign out")
                            }
                        } else {
                            Button(
                                onClick = { showPremiumWebView = true },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Sign in with YouTube")
                            }
                        }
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
                    position = SegmentPosition.MIDDLE
                )
                SegmentedToggleRow(
                    title = "DeArrow anti-clickbait titles",
                    checked = settings.deArrowEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(deArrowEnabled = checked) }
                    },
                    position = SegmentPosition.BOTTOM
                )
            }
        }

        item(key = "codec_group") {
            SettingsGroupSection(title = "Video codec") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Preferred streaming codec",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Hardware-decoded AV1 delivers sharper video using less data when supported",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VideoCodecPreference.entries.forEach { codec ->
                                val selected = settings.preferredVideoCodec == codec
                                Surface(
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePress(0.90f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .semantics { this.selected = selected }
                                        .clickable(role = Role.RadioButton) {
                                            onUpdateSettings { it.copy(preferredVideoCodec = codec) }
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = codec.label,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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
                    position = SegmentPosition.MIDDLE
                )
                SegmentedToggleRow(
                    title = "Match display refresh rate",
                    supportingText = "Adjust screen refresh rate to video frame rate to reduce judder",
                    checked = settings.matchDisplayRefreshRate,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(matchDisplayRefreshRate = checked) }
                    },
                    position = SegmentPosition.BOTTOM
                )
            }
        }
    }

    if (showPremiumWebView) {
        Dialog(
            onDismissRequest = { showPremiumWebView = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Sign in to YouTube",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { showPremiumWebView = false }) {
                                Text("Cancel")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val cookies = CookieManager.getInstance()
                                        .getCookie("https://www.youtube.com")
                                    onSetPremiumCookies(cookies)
                                    showPremiumWebView = false
                                }
                            ) {
                                Text("Done")
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(520.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                CookieManager.getInstance().setAcceptCookie(true)
                                WebView(ctx).apply {
                                    this.settings.javaScriptEnabled = true
                                    this.settings.domStorageEnabled = true
                                    this.settings.allowFileAccess = false
                                    this.settings.allowContentAccess = false
                                    this.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            return !SecurityGuards.isTrustedSignInHttpsUrl(request?.url?.toString())
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            if (!SecurityGuards.isTrustedYouTubeHttpsUrl(url)) return
                                            val cookies = CookieManager.getInstance()
                                                .getCookie("https://www.youtube.com")
                                            if (!cookies.isNullOrBlank() &&
                                                (cookies.contains("SAPISID=") || cookies.contains("__Secure-3PAPISID="))
                                            ) {
                                                onSetPremiumCookies(cookies)
                                                showPremiumWebView = false
                                            }
                                        }
                                    }
                                    loadUrl("https://m.youtube.com/")
                                }
                            },
                            onReset = {},
                            onRelease = { webView ->
                                webView.stopLoading()
                                webView.destroy()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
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
            .tactilePress(0.98f)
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
