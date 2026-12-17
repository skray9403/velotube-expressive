package com.velotube.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.velotube.data.NewPipeEngine
import com.velotube.data.PoTokenManager
import com.velotube.data.VeloTubeLocalStore
import com.velotube.data.VeloTubeMediaCache
import com.velotube.data.YouTubeBackend
import com.velotube.model.FeedFilter
import com.velotube.model.SampleData
import com.velotube.model.SearchScope
import com.velotube.model.VeloTubeRoute
import com.velotube.model.VeloTubeSettings
import com.velotube.model.VeloTubeUiState
import com.velotube.model.VideoComment
import kotlinx.coroutines.Dispatchers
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

    // Isolated high-frequency playback progress state: prevents whole-tree recompositions during playback
    private val _playbackProgress = MutableStateFlow(
        SampleData.videos.associate { it.id to it.initialProgress }
    )
    val playbackProgress: StateFlow<Map<String, Float>> = _playbackProgress.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var playbackJob: Job? = null
    private var syncJob: Job? = null
    private var searchJob: Job? = null
    private var streamJob: Job? = null

    init {
        hydrateFromLocalCache()
        refreshYouTubeFeed(silent = true)
        PoTokenManager.warmUpPoTokenAsync()
    }

    private fun hydrateFromLocalCache() {
        val savedProgress = VeloTubeLocalStore.getAllWatchProgress()
        if (savedProgress.isNotEmpty()) {
            _playbackProgress.update { it + savedProgress }
        }
        val snap = VeloTubeLocalStore.loadFeedSnapshot() ?: return
        if (snap.videos.isEmpty() && snap.playlists.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                videos = if (snap.videos.isNotEmpty()) snap.videos else state.videos,
                channels = if (snap.channels.isNotEmpty()) snap.channels else state.channels,
                playlists = if (snap.playlists.isNotEmpty()) snap.playlists else state.playlists,
                isYouTubePremiumSignedIn = NewPipeEngine.isSignedInWithPremiumCookies,
                lastSyncedLabel = "Cached"
            )
        }
    }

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
                isPlayerExpanded = false,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }
    }

    fun openChannel(channelId: String) {
        _uiState.update { state ->
            val target = VeloTubeRoute.ChannelDetail(channelId)
            if (state.currentRoute == target) {
                return@update state.copy(isPlayerExpanded = false, isFullscreen = false, contextMenuVideoId = null)
            }
            state.copy(
                backStack = state.backStack + target,
                isPlayerExpanded = false,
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
        if (current.isPlayerExpanded) {
            _uiState.update { it.copy(isPlayerExpanded = false) }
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
        val stateNow = _uiState.value
        val alreadyActive = stateNow.activeVideoId == videoId && stateNow.extractedPlayback?.videoId == videoId
        val cachedPlayback = if (alreadyActive) stateNow.extractedPlayback else NewPipeEngine.getCached(videoId)
        val hasInstantStream = cachedPlayback != null
        val targetVideo = stateNow.videos.firstOrNull { it.id == videoId }
            ?: stateNow.remoteSearchResults.firstOrNull { it.id == videoId }

        Log.i("VeloTubePlayer", "TAP_TO_OPEN videoId=$videoId cacheHit=$hasInstantStream")

        _uiState.update { state ->
            val mergedVideos = if (targetVideo != null && state.videos.none { it.id == videoId }) {
                listOf(targetVideo) + state.videos
            } else {
                state.videos
            }
            state.copy(
                videos = mergedVideos,
                activeVideoId = videoId,
                isPlayerExpanded = true,
                isPlaying = true,
                isLoadingStream = if (hasInstantStream) false else (targetVideo?.isRealYouTube == true),
                streamError = null,
                extractedPlayback = cachedPlayback,
                selectedQualityId = if (alreadyActive) state.selectedQualityId else null,
                selectedAudioTrackId = if (alreadyActive) state.selectedAudioTrackId else cachedPlayback?.defaultAudio?.id,
                selectedCaptionId = if (alreadyActive) state.selectedCaptionId else null,
                contextMenuVideoId = null,
                isFullscreen = false
            )
        }

        if (targetVideo != null && targetVideo.isRealYouTube) {
            playbackJob?.cancel()
            if (!hasInstantStream) {
                streamJob?.cancel()
                streamJob = viewModelScope.launch {
                    val extracted = NewPipeEngine.extractPlayback(targetVideo.id)
                    _uiState.update { state ->
                        if (state.activeVideoId != targetVideo.id) return@update state
                        val badge = extracted?.defaultQuality?.label
                            ?: if (extracted?.hlsUrl != null) "Auto HLS" else null
                        val updatedVideos = if (extracted != null) {
                            state.videos.map { v ->
                                if (v.id == targetVideo.id) {
                                    v.copy(
                                        durationSec = if (extracted.durationSec > 0) extracted.durationSec else v.durationSec,
                                        qualityBadge = badge ?: v.qualityBadge
                                    )
                                } else v
                            }
                        } else state.videos
                        state.copy(
                            videos = updatedVideos,
                            extractedPlayback = extracted,
                            selectedAudioTrackId = extracted?.defaultAudio?.id,
                            isLoadingStream = false,
                            streamError = if (extracted == null) "Couldn't load stream. Tap to retry." else null
                        )
                    }
                }
            }
            enrichVideoMetadata(targetVideo.id, targetVideo.durationSec)
        } else {
            ensurePlaybackLoop()
        }
    }

    fun playNextInQueue(videoId: String) {
        _uiState.update { state ->
            val updated = listOf(videoId) + state.queueVideoIds.filterNot { it == videoId }
            state.copy(queueVideoIds = updated)
        }
        emitMessage("Playing next in queue")
    }

    fun addToQueueEnd(videoId: String) {
        _uiState.update { state ->
            val updated = state.queueVideoIds.filterNot { it == videoId } + videoId
            state.copy(queueVideoIds = updated)
        }
        emitMessage("Added to end of queue")
    }

    fun playNextVideo() {
        val state = _uiState.value
        val activeId = state.activeVideoId ?: return
        val queuedId = state.queueVideoIds.firstOrNull { it != activeId }
        if (queuedId != null) {
            _uiState.update { it.copy(queueVideoIds = it.queueVideoIds.filterNot { id -> id == queuedId }) }
            openVideo(queuedId)
            return
        }
        val next = state.visibleVideos.firstOrNull { it.id != activeId } ?: return
        openVideo(next.id)
    }

    fun selectQuality(qualityId: String?) {
        _uiState.update { state ->
            val label = if (qualityId == null) {
                "Auto"
            } else {
                state.extractedPlayback?.videoQualities?.firstOrNull { it.id == qualityId }?.label ?: "Auto"
            }
            state.copy(selectedQualityId = qualityId).also {
                emitMessage("Quality: $label")
            }
        }
    }

    fun selectAudioTrack(audioTrackId: String?) {
        _uiState.update { state ->
            val label = state.extractedPlayback?.audioTracks?.firstOrNull { it.id == audioTrackId }?.label ?: "Default"
            emitMessage("Audio: $label")
            state.copy(selectedAudioTrackId = audioTrackId)
        }
    }

    fun selectCaption(captionId: String?) {
        _uiState.update { state ->
            val label = if (captionId == null) {
                "Off"
            } else {
                state.extractedPlayback?.captions?.firstOrNull { it.id == captionId }?.label ?: "On"
            }
            emitMessage("Captions: $label")
            state.copy(
                selectedCaptionId = captionId,
                captionsEnabled = captionId != null
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        val label = if (clamped == 1.0f) "Normal (1x)" else "${clamped}x"
        emitMessage("Playback speed: $label")
    }

    fun toggleAutoplay() {
        val next = !_uiState.value.autoplayEnabled
        _uiState.update { it.copy(autoplayEnabled = next) }
        emitMessage(if (next) "Autoplay is on" else "Autoplay is off")
    }

    fun toggleLoopVideo() {
        val next = !_uiState.value.loopVideo
        _uiState.update { it.copy(loopVideo = next) }
        emitMessage(if (next) "Loop video on" else "Loop video off")
    }

    fun toggleAmbientMode() {
        val next = !_uiState.value.ambientMode
        _uiState.update { it.copy(ambientMode = next) }
    }

    fun toggleStableVolume() {
        val next = !_uiState.value.stableVolume
        _uiState.update { it.copy(stableVolume = next) }
        emitMessage(if (next) "Stable volume on" else "Stable volume off")
    }

    fun setSleepTimer(minutes: Int?) {
        _uiState.update { it.copy(sleepTimerMinutes = minutes) }
        emitMessage(if (minutes == null) "Sleep timer off" else "Sleep timer set for $minutes min")
    }

    fun toggleStatsForNerds() {
        _uiState.update { it.copy(statsForNerds = !it.statsForNerds) }
    }

    fun setYouTubePremiumCookies(cookies: String?) {
        NewPipeEngine.setYouTubeCookies(cookies)
        val signedIn = NewPipeEngine.isSignedInWithPremiumCookies
        _uiState.update { it.copy(isYouTubePremiumSignedIn = signedIn) }
        emitMessage(
            if (signedIn) "YouTube Premium session active — 1080p Enhanced bitrate enabled"
            else "Signed out of YouTube session"
        )
        if (signedIn) {
            refreshYouTubeFeed(silent = false)
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                VeloTubeLocalStore.clearFeedCache()
                VeloTubeMediaCache.clearAll()
            }
        }
        val activeId = _uiState.value.activeVideoId
        if (activeId != null) {
            _uiState.update { it.copy(extractedPlayback = null) }
            openVideo(activeId)
        }
    }

    fun minimizePlayer() {
        _uiState.update { it.copy(isPlayerExpanded = false, isFullscreen = false) }
    }

    fun expandPlayer() {
        _uiState.update { state ->
            if (state.activeVideoId != null) state.copy(isPlayerExpanded = true) else state
        }
    }

    fun updateLiveProgress(videoId: String, fraction: Float) {
        _playbackProgress.update { it + (videoId to fraction.coerceIn(0f, 1f)) }
    }

    fun retryActiveStream() {
        val id = _uiState.value.activeVideoId ?: return
        _uiState.update { it.copy(extractedPlayback = null) }
        openVideo(id)
    }

    private fun enrichVideoMetadata(videoId: String, durationSec: Int) {
        val settings = _uiState.value.settings
        viewModelScope.launch {
            launch {
                val liveComments = YouTubeBackend.fetchComments(videoId)
                if (liveComments.isNotEmpty()) {
                    _uiState.update { state ->
                        val localOwn = state.commentsByVideoId[videoId].orEmpty().filter { it.author == "You" }
                        state.copy(
                            commentsByVideoId = state.commentsByVideoId + (videoId to (localOwn + liveComments))
                        )
                    }
                }
            }
            val info = YouTubeBackend.fetchEnrichment(
                videoId = videoId,
                durationSec = durationSec,
                fetchDislikes = settings.returnYouTubeDislike,
                fetchSponsor = settings.sponsorBlockAutoSkip
            )
            if (info.likes != null || info.dislikes != null || info.sponsorSegment != null) {
                _uiState.update { state ->
                    state.copy(
                        videos = state.videos.map { v ->
                            if (v.id == videoId) {
                                v.copy(
                                    likesCount = info.likes ?: v.likesCount,
                                    dislikesCount = info.dislikes ?: v.dislikesCount,
                                    sponsorSegment = info.sponsorSegment ?: v.sponsorSegment
                                )
                            } else v
                        }
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        _uiState.update { state ->
            if (state.activeVideoId == null) state
            else state.copy(isPlaying = !state.isPlaying)
        }
        val active = _uiState.value.activeVideo
        if (_uiState.value.isPlaying && active != null && !active.isRealYouTube) {
            ensurePlaybackLoop()
        } else {
            playbackJob?.cancel()
        }
    }

    fun seekBySeconds(deltaSeconds: Int) {
        val video = _uiState.value.activeVideo ?: return
        val currentProgress = _playbackProgress.value[video.id] ?: 0f
        val deltaFraction = deltaSeconds.toFloat() / video.durationSec.toFloat()
        seekToFraction((currentProgress + deltaFraction).coerceIn(0f, 1f))
    }

    fun seekToFraction(fraction: Float) {
        val videoId = _uiState.value.activeVideoId ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        _playbackProgress.update { it + (videoId to clamped) }
    }

    fun dismissMiniPlayer() {
        playbackJob?.cancel()
        streamJob?.cancel()
        _uiState.update { state ->
            state.copy(
                activeVideoId = null,
                isPlayerExpanded = false,
                extractedPlayback = null,
                selectedQualityId = null,
                selectedAudioTrackId = null,
                selectedCaptionId = null,
                isLoadingStream = false,
                streamError = null,
                isPlaying = false,
                isFullscreen = false
            )
        }
    }

    fun toggleCaptions() {
        _uiState.update { state ->
            val next = !state.captionsEnabled
            val autoId = if (next) {
                state.selectedCaptionId ?: state.extractedPlayback?.captions?.firstOrNull()?.id
            } else null
            state.copy(
                captionsEnabled = next,
                selectedCaptionId = autoId
            )
        }
    }

    fun setFullscreen(enabled: Boolean) {
        _uiState.update { it.copy(isFullscreen = enabled) }
    }

    fun setFeedFilter(filter: FeedFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(remoteSearchResults = emptyList(), isSearchingRemote = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isSearchingRemote = true) }
            val (videos, newChannels) = YouTubeBackend.searchYouTube(trimmed)
            _uiState.update { state ->
                val existingIds = state.channels.map { it.id }.toSet()
                val mergedChannels = state.channels + newChannels.filterNot { it.id in existingIds }
                state.copy(
                    channels = mergedChannels,
                    remoteSearchResults = videos,
                    isSearchingRemote = false
                )
            }
        }
    }

    fun setSearchScope(scope: SearchScope) {
        _uiState.update { it.copy(searchScope = scope) }
    }

    fun triggerSync() {
        refreshYouTubeFeed(silent = false)
    }

    private fun refreshYouTubeFeed(silent: Boolean) {
        if (_uiState.value.isSyncing) return
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, lastSyncedLabel = "Syncing") }
            val cookies = NewPipeEngine.currentCookies
            val authHeader = NewPipeEngine.buildAuthHeader()
            val authSync = if (!cookies.isNullOrBlank() && !authHeader.isNullOrBlank()) {
                YouTubeBackend.fetchAuthenticatedAccountSync(cookies, authHeader)
            } else null

            val rssVideos = if (authSync == null || authSync.homeVideos.isEmpty()) {
                YouTubeBackend.fetchSubscriptionsFeed(_uiState.value.channels.take(15))
            } else emptyList()

            val liveVideos = if (authSync != null && authSync.homeVideos.isNotEmpty()) {
                authSync.homeVideos
            } else {
                rssVideos
            }
            _uiState.update { state ->
                val mergedVideos = if (liveVideos.isNotEmpty()) liveVideos else state.videos
                val mergedChannels = if (authSync != null && authSync.channels.isNotEmpty()) {
                    val existingIds = state.channels.map { it.id }.toSet()
                    state.channels + authSync.channels.filter { it.id !in existingIds }
                } else state.channels
                val mergedPlaylists = if (authSync != null && authSync.playlists.isNotEmpty()) {
                    val existingIds = state.playlists.map { it.id }.toSet()
                    authSync.playlists + state.playlists.filter { it.id !in existingIds }
                } else state.playlists
                state.copy(
                    videos = mergedVideos,
                    channels = mergedChannels,
                    playlists = mergedPlaylists,
                    isYouTubePremiumSignedIn = NewPipeEngine.isSignedInWithPremiumCookies,
                    isSyncing = false,
                    lastSyncedLabel = when {
                        authSync != null && authSync.homeVideos.isNotEmpty() -> "Account Synced"
                        liveVideos.isNotEmpty() -> "Live"
                        else -> "Synced"
                    }
                )
            }
            val snapState = _uiState.value
            if (liveVideos.isNotEmpty() || (authSync != null && authSync.playlists.isNotEmpty())) {
                VeloTubeLocalStore.saveFeedSnapshot(
                    videos = snapState.videos,
                    channels = snapState.channels,
                    playlists = snapState.playlists,
                    historyIds = authSync?.historyVideoIds.orEmpty()
                )
            }
            if (liveVideos.isNotEmpty() && _uiState.value.settings.http3CronetPrewarm) {
                // Pre-warm NewPipeExtractor + Rhino JS and pre-extract top 3 feed videos in parallel
                liveVideos.filter { it.isRealYouTube }.take(3).forEachIndexed { index, v ->
                    viewModelScope.launch {
                        NewPipeEngine.prefetch(v.id, warmBytes = index < 2)
                    }
                }
            }
            if (!silent) {
                emitMessage(if (liveVideos.isNotEmpty()) "Synced ${liveVideos.size} YouTube uploads" else "Using cached library")
            }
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
            val nextDisliked = if (videoId in state.dislikedIds) state.dislikedIds - videoId else state.dislikedIds + videoId
            state.copy(
                dislikedIds = nextDisliked,
                likedIds = if (videoId in nextDisliked) state.likedIds - videoId else state.likedIds
            )
        }
    }

    fun toggleLike(videoId: String) {
        _uiState.update { state ->
            val updated = if (videoId in state.likedIds) state.likedIds - videoId else state.likedIds + videoId
            state.copy(
                likedIds = updated,
                dislikedIds = if (videoId in updated) state.dislikedIds - videoId else state.dislikedIds
            )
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
                    val nextIds = if (exists) playlist.videoIds - videoId else playlist.videoIds + videoId
                    playlist.copy(videoIds = nextIds)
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
        emitMessage("Link copied to clipboard")
    }

    fun notifyCastPrompt() {
        emitMessage("Searching for nearby Cast devices...")
    }

    private fun ensurePlaybackLoop() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val state = _uiState.value
                val video = state.activeVideo ?: break
                if (!state.isPlaying || video.isRealYouTube) break

                val current = _playbackProgress.value[video.id] ?: 0f
                val step = (1f / video.durationSec.toFloat()) * state.playbackSpeed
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
                    if (state.loopVideo) {
                        _playbackProgress.update { it + (video.id to 0f) }
                    } else {
                        _playbackProgress.update { it + (video.id to 1f) }
                        _uiState.update { it.copy(isPlaying = false) }
                        if (state.autoplayEnabled) {
                            playNextVideo()
                        }
                        break
                    }
                } else {
                    _playbackProgress.update { it + (video.id to next) }
                }
            }
        }
    }

    private fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
