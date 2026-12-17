package com.velotube.ui.screens

import com.velotube.ui.components.VeloIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.model.SearchScope
import com.velotube.model.VeloTubeUiState
import com.velotube.ui.components.VideoThumbnailArtwork

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    state: VeloTubeUiState,
    bottomPadding: PaddingValues,
    onSelectScope: (SearchScope) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenVideoMenu: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val results = remember(state.visibleVideos, state.remoteSearchResults, state.searchQuery, state.searchScope) { state.searchResults() }
    val haptics = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "scope_chips", contentType = "scope_chips") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchScope.entries.forEach { scope ->
                    FilterChip(
                        selected = state.searchScope == scope,
                        onClick = { onSelectScope(scope) },
                        label = { Text(scope.label) }
                    )
                }
            }
        }

        item(key = "section_label", contentType = "section_label") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                if (state.isSearchingRemote) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                }
                Text(
                    text = when {
                        state.isSearchingRemote -> "Searching YouTube..."
                        state.searchQuery.isBlank() -> when (state.searchScope) {
                            SearchScope.LIBRARY -> "From your library"
                            SearchScope.YOUTUBE -> "Recommended"
                            SearchScope.ALL -> "From your subscriptions"
                        }
                        else -> "Results (${results.size})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (results.isEmpty()) {
            item(key = "empty_search", contentType = "empty_state") {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No matching videos",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Try a different title, channel, or scope.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(results, key = { "search_${it.id}" }, contentType = { "search_row" }) { video ->
                val channel = state.channelFor(video.channelId)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onOpenVideo(video.id) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenVideoMenu(video.id)
                            }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                    ) {
                        VideoThumbnailArtwork(
                            video = video,
                            modifier = Modifier
                                .width(124.dp)
                                .height(70.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${channel.name} · ${video.tag}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onOpenVideoMenu(video.id) }) {
                            Icon(
                                imageVector = VeloIcons.MoreVert,
                                contentDescription = "More options for ${video.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
