package com.velotube.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.velotube.model.FeedFilter
import com.velotube.model.SearchScope
import com.velotube.model.VeloTubeRoute
import com.velotube.model.VeloTubeSettings
import com.velotube.model.VeloTubeUiState
import com.velotube.model.VideoComment
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VeloTubeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VeloTubeUiState())
    val uiState: StateFlow<VeloTubeUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var playbackJob: Job? = null
    private var syncJob: Job? = null

    fun selectTopLevelTab(route: VeloTubeRoute) {
        _uiState.update { state ->
            if (state.currentRoute == route) return@update state
            val nextStack = if (route is VeloTubeRoute.Home) {
                listOf(VeloTubeRoute.Home)
            } else {
                listOf(VeloTubeRoute.Home, route)
            }
            state.copy(
                backStack = nextStack,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }
    }

    fun openChannel(channelId: String) {
        _uiState.update { state ->
            val target = VeloTubeRoute.ChannelDetail(channelId)
            if (state.currentRoute == target) return@update state
            // If coming from Watch directly over this Channel, pop back instead of stacking
            if (state.currentRoute is VeloTubeRoute.Watch && state.previousRoute == target) {
                return@update state.copy(
                    backStack = state.backStack.dropLast(1),
                    contextMenuVideoId = null,
                    isFullscreen = false
                )
            }
            state.copy(
                backStack = state.backStack + target,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }
    }

    fun navigateTo(route: VeloTubeRoute) {
        _uiState.update { state ->
            if (state.currentRoute == route) return@update state
            state.copy(
                backStack = state.backStack + route,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.isFullscreen) {
            _uiState.update { it.copy(isFullscreen = false) }
            return true
        }
        if (current.contextMenuVideoId != null) {
            _uiState.update { it.copy(contextMenuVideoId = null) }
            return true
        }
        if (current.backStack.size <= 1) return false
        _uiState.update { state ->
            state.copy(backStack = state.backStack.dropLast(1))
        }
        return true
    }

    fun openVideo(videoId: String) {
        _uiState.update { state ->
            val currentRoute = state.currentRoute
            val nextStack = if (currentRoute is VeloTubeRoute.Watch) {
                state.backStack.dropLast(1) + VeloTubeRoute.Watch(videoId)
            } else {
                state.backStack + VeloTubeRoute.Watch(videoId)
            }
            state.copy(
                backStack = nextStack,
                activeVideoId = videoId,
                isPlaying = true,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }
        ensurePlaybackLoop()
    }

    fun togglePlayPause() {
        _uiState.update { state ->
            if (state.activeVideoId == null) state
            else state.copy(isPlaying = !state.isPlaying)
        }
        if (_uiState.value.isPlaying) {
            ensurePlaybackLoop()
        } else {
            playbackJob?.cancel()
        }
    }

    fun seekBySeconds(deltaSeconds: Int) {
        val video = _uiState.value.activeVideo ?: return
        val currentProgress = _uiState.value.progressFor(video.id)
        val deltaFraction = deltaSeconds.toFloat() / video.durationSec.toFloat()
        seekToFraction((currentProgress + deltaFraction).coerceIn(0f, 1f))
    }

    fun seekToFraction(fraction: Float) {
        val videoId = _uiState.value.activeVideoId ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        _uiState.update { state ->
            state.copy(
                progressByVideoId = state.progressByVideoId + (videoId to clamped)
            )
        }
    }

    fun dismissMiniPlayer() {
        playbackJob?.cancel()
        _uiState.update { state ->
            state.copy(activeVideoId = null, isPlaying = false)
        }
    }

    fun toggleCaptions() {
        _uiState.update { it.copy(captionsEnabled = !it.captionsEnabled) }
    }

    fun setFullscreen(enabled: Boolean) {
        _uiState.update { it.copy(isFullscreen = enabled) }
    }

    fun setFeedFilter(filter: FeedFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchScope(scope: SearchScope) {
        _uiState.update { it.copy(searchScope = scope) }
    }

    fun triggerSync() {
        if (_uiState.value.isSyncing) return
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, lastSyncedLabel = "Syncing") }
            delay(1_150L)
            _uiState.update { it.copy(isSyncing = false, lastSyncedLabel = "Synced") }
            emitMessage("Subscriptions and Watch later synced")
        }
    }

    fun toggleWatchLater(videoId: String) {
        var added = false
        _uiState.update { state ->
            val exists = videoId in state.watchLaterIds
            added = !exists
            val updated = if (exists) state.watchLaterIds - videoId else listOf(videoId) + state.watchLaterIds
            state.copy(watchLaterIds = updated)
        }
        emitMessage(if (added) "Saved to Watch later" else "Removed from Watch later")
    }

    fun toggleDislike(videoId: String) {
        _uiState.update { state ->
            val nextDisliked = if (videoId in state.dislikedIds) {
                state.dislikedIds - videoId
            } else {
                state.dislikedIds + videoId
            }
            state.copy(
                dislikedIds = nextDisliked,
                likedIds = if (videoId in nextDisliked) state.likedIds - videoId else state.likedIds
            )
        }
    }

    fun toggleLike(videoId: String) {
        _uiState.update { state ->
            val updated = if (videoId in state.likedIds) state.likedIds - videoId else state.likedIds + videoId
            state.copy(likedIds = updated, dislikedIds = if (videoId in updated) state.dislikedIds - videoId else state.dislikedIds)
        }
    }

    fun toggleSubscribe(channelId: String) {
        val channel = _uiState.value.channelFor(channelId)
        var subscribed = false
        _uiState.update { state ->
            val exists = channelId in state.subscribedChannelIds
            subscribed = !exists
            val updated = if (exists) state.subscribedChannelIds - channelId else state.subscribedChannelIds + channelId
            state.copy(subscribedChannelIds = updated)
        }
        emitMessage(if (subscribed) "Subscribed to ${channel.name}" else "Unsubscribed from ${channel.name}")
    }

    fun toggleVideoInPlaylist(playlistId: String, videoId: String) {
        var playlistName = ""
        var added = false
        _uiState.update { state ->
            val updatedPlaylists = state.playlists.map { playlist ->
                if (playlist.id != playlistId) {
                    playlist
                } else {
                    playlistName = playlist.name
                    val exists = videoId in playlist.videoIds
                    added = !exists
                    playlist.copy(
                        videoIds = if (exists) playlist.videoIds - videoId else playlist.videoIds + videoId
                    )
                }
            }
            state.copy(playlists = updatedPlaylists)
        }
        if (playlistName.isNotEmpty()) {
            emitMessage(if (added) "Added to $playlistName" else "Removed from $playlistName")
        }
    }

    fun hideVideo(videoId: String) {
        _uiState.update { state ->
            state.copy(
                hiddenVideoIds = state.hiddenVideoIds + videoId,
                contextMenuVideoId = null
            )
        }
        emitMessage("Video hidden from feed")
    }

    fun addComment(videoId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val newComment = VideoComment(
            id = "cm_${System.currentTimeMillis()}",
            author = "You",
            age = "Just now",
            text = trimmed
        )
        _uiState.update { state ->
            val existing = state.commentsByVideoId[videoId].orEmpty()
            state.copy(
                commentsByVideoId = state.commentsByVideoId + (videoId to (listOf(newComment) + existing))
            )
        }
        emitMessage("Comment posted")
    }

    fun openContextMenu(videoId: String) {
        _uiState.update { it.copy(contextMenuVideoId = videoId) }
    }

    fun closeContextMenu() {
        _uiState.update { it.copy(contextMenuVideoId = null) }
    }

    fun updateSettings(transform: (VeloTubeSettings) -> VeloTubeSettings) {
        _uiState.update { state ->
            state.copy(settings = transform(state.settings))
        }
    }

    fun notifyLinkCopied() {
        emitMessage("Link copied")
    }

    fun notifyCastPrompt() {
        emitMessage("Searching for Cast devices")
    }

    private fun ensurePlaybackLoop() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val state = _uiState.value
                val video = state.activeVideo ?: break
                if (!state.isPlaying) break

                val current = state.progressFor(video.id)
                val step = 1f / video.durationSec.toFloat()
                var next = current + step

                val segment = video.sponsorSegment
                if (
                    state.settings.sponsorBlockAutoSkip &&
                    segment != null &&
                    next in segment.startFraction..segment.endFraction
                ) {
                    next = (segment.endFraction + 0.005f).coerceAtMost(1f)
                    emitMessage("Sponsor segment skipped")
                }

                if (next >= 1f) {
                    _uiState.update {
                        it.copy(
                            progressByVideoId = it.progressByVideoId + (video.id to 1f),
                            isPlaying = false
                        )
                    }
                    break
                } else {
                    _uiState.update {
                        it.copy(progressByVideoId = it.progressByVideoId + (video.id to next))
                    }
                }
            }
        }
    }

    private fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
