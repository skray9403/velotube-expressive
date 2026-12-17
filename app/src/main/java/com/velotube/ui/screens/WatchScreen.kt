package com.velotube.ui.screens

import com.velotube.playback.YouTubeRangeDataSource

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.velotube.model.VideoCodecPreference
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import android.view.SurfaceView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.PictureInPictureParams
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Format
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.velotube.data.CaptionCue
import com.velotube.data.CaptionEngine
import com.velotube.data.DeArrowClient
import com.velotube.ui.theme.PlayerDynamicPalette
import com.velotube.ui.theme.PlayerPaletteEngine
import com.velotube.data.SponsorBlockClient
import com.velotube.data.SponsorBlockSegment
import com.velotube.data.VeloTubeMediaCache
import com.velotube.data.VeloTubeLocalStore
import com.velotube.playback.DashManifestBuilder
import com.velotube.playback.PictureInPictureCompat
import com.velotube.playback.VeloTubePlayerHost
import com.velotube.ui.components.StoryboardScrubPreview
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.velotube.data.ChunkedYouTubeDataSource
import com.velotube.data.ExtractedPlayback
import com.velotube.data.NewPipeEngine
import com.velotube.model.Channel
import com.velotube.model.VeloTubeUiState
import com.velotube.model.Video
import com.velotube.model.VideoComment
import com.velotube.model.formatCount
import com.velotube.model.formatTime
import com.velotube.ui.components.ChannelAvatar
import com.velotube.ui.components.VeloIcons
import com.velotube.ui.components.VideoThumbnailArtwork
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PLAYER_TAG = "VeloTubePlayer"

private fun projectMomentum(velocityPxPerSec: Float, decelRate: Float = 0.9945f): Float {
    return (velocityPxPerSec / 1000f) * decelRate / (1f - decelRate)
}

private fun Modifier.tactilePress(pressedScale: Float = 0.95f): Modifier = this

private enum class PipCorner {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END
}

private enum class PlayerSheetPage {
    NONE,
    MAIN,
    MORE,
    QUALITY,
    SPEED,
    CAPTIONS,
    AUDIO,
    SLEEP_TIMER,
    CHAPTERS
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PersistentYouTubePlayerOverlay(
    state: VeloTubeUiState,
    isInSystemPip: Boolean = false,
    progressFlow: StateFlow<Map<String, Float>>,
    onMinimize: () -> Unit,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onToggleCaptions: () -> Unit,
    onCastClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onLiveProgress: (String, Float) -> Unit,
    onRetryStream: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleDislike: (String) -> Unit,
    onToggleWatchLater: (String) -> Unit,
    onOpenPlaylistMenu: (String) -> Unit,
    onShareVideo: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onPlayNext: () -> Unit,
    onSelectQuality: (String?) -> Unit,
    onSelectAudioTrack: (String?) -> Unit,
    onSelectCaption: (String?) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onToggleAutoplay: () -> Unit,
    onToggleLoopVideo: () -> Unit,
    onToggleAmbientMode: () -> Unit,
    onToggleStableVolume: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onToggleStatsForNerds: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = state.activeVideo ?: return
    val channel = state.channelFor(video.channelId)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Avoid collecting progressFlow at the top of WatchScreen (was causing 386 UI frames/10s!)

    // Single persistent MediaSessionService-backed ExoPlayer (survives lock-screen, background audio & System PiP)
    val exoPlayer = remember(context) { VeloTubePlayerHost.getOrCreatePlayer(context) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    // IMPORTANT: Keep player state holders unkeyed (remember, NOT remember(video.id))
    // because exoPlayer and its Player.Listener live across video switches!
    // Keying them on video.id caused stale closures where Video #2's onRenderedFirstFrame /
    // onVideoSizeChanged / onPlaybackStateChanged mutated Video #1's orphaned states.
    var isVideoReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var livePositionMs by remember { mutableLongStateOf(0L) }
    var liveDurationMs by remember { mutableLongStateOf(video.durationSec * 1000L) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var videoWidthPx by remember { mutableIntStateOf(0) }
    var videoHeightPx by remember { mutableIntStateOf(0) }
    var videoFps by remember { mutableFloatStateOf(0f) }
    var selectedQualityFps by remember { mutableIntStateOf(0) }
    var forceSafeFallback by remember { mutableStateOf(false) }
    var activeVideoCodec by remember { mutableStateOf("") }
    var activeVideoBitrateBps by remember { mutableIntStateOf(0) }
    var activeColorTransfer by remember { mutableIntStateOf(Format.NO_VALUE) }
    var droppedFramesTotal by remember { mutableIntStateOf(0) }
    var isBoost2xActive by remember { mutableStateOf(false) }
    var edgeOverlayLabel by remember { mutableStateOf<String?>(null) }
    var edgeOverlayFraction by remember { mutableFloatStateOf(0.5f) }
    var isEdgeOverlayRight by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var lastScrubChapterIdx by remember { mutableIntStateOf(-1) }
    var sponsorSegments by remember { mutableStateOf<List<SponsorBlockSegment>>(emptyList()) }
    var deArrowTitle by remember { mutableStateOf<String?>(null) }
    var dynamicPalette by remember(video.id) {
        mutableStateOf(
            PlayerPaletteEngine.cachedOrNull(video.id)
                ?: PlayerDynamicPalette.fromFallback(video.ambientGlow)
        )
    }
    LaunchedEffect(video.id, video.thumbnailUrl) {
        dynamicPalette = PlayerPaletteEngine.extractForVideo(
            videoId = video.id,
            thumbnailUrl = video.thumbnailUrl,
            fallbackColor = video.ambientGlow
        )
    }
    val dynamicAccent by animateColorAsState(
        targetValue = dynamicPalette.accent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "playerDynamicAccent"
    )
    val dynamicAmbient by animateColorAsState(
        targetValue = dynamicPalette.ambient,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "playerDynamicAmbient"
    )
    var captionCues by remember { mutableStateOf<List<CaptionCue>>(emptyList()) }
    var httpRetryAttemptedForId by remember { mutableStateOf<String?>(null) }
    var skippedSegmentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var skippedBannerSegment by remember { mutableStateOf<SponsorBlockSegment?>(null) }

    LaunchedEffect(video.id) {
        isVideoReady = false
        isBuffering = true
        playerError = null
        livePositionMs = 0L
        liveDurationMs = video.durationSec * 1000L
        videoAspectRatio = 16f / 9f
        videoWidthPx = 0
        videoHeightPx = 0
        videoFps = 0f
        forceSafeFallback = false
        activeVideoCodec = ""
        activeVideoBitrateBps = 0
        activeColorTransfer = Format.NO_VALUE
        droppedFramesTotal = 0
        isBoost2xActive = false
        isScrubbing = false
        lastScrubChapterIdx = -1
        sponsorSegments = emptyList()
        skippedSegmentIds = emptySet()
        skippedBannerSegment = null
        sponsorSegments = SponsorBlockClient.fetchSegments(video.id)
        deArrowTitle = if (state.settings.deArrowEnabled) {
            DeArrowClient.fetchBranding(video.id)?.title
        } else null
    }

    LaunchedEffect(state.captionsEnabled, state.selectedCaptionId, state.extractedPlayback?.videoId) {
        val pb = state.extractedPlayback
        if (!state.captionsEnabled || pb == null) {
            captionCues = emptyList()
            return@LaunchedEffect
        }
        val track = pb.captions.firstOrNull { it.id == state.selectedCaptionId }
            ?: pb.captions.firstOrNull { !it.isAutoGenerated }
            ?: pb.captions.firstOrNull()
        captionCues = if (track != null) CaptionEngine.loadCues(track.url) else emptyList()
    }

    LaunchedEffect(skippedBannerSegment?.uuid) {
        if (skippedBannerSegment != null) {
            delay(3_500L)
            skippedBannerSegment = null
        }
    }

    var videoBoundsInWindow by remember { mutableStateOf<android.graphics.Rect?>(null) }

    // Keep Android 12+ auto-enter System PiP synced with live playing state + exact sourceRectHint
    LaunchedEffect(activity, state.isPlaying, videoAspectRatio, videoBoundsInWindow, isInSystemPip) {
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val safeAr = videoAspectRatio.coerceIn(0.45f, 2.35f)
                val rational = Rational((safeAr * 100).roundToInt(), 100)
                val builder = PictureInPictureParams.Builder()
                    .setAspectRatio(rational)
                    .setAutoEnterEnabled(state.isPlaying && !isInSystemPip)
                    .setSeamlessResizeEnabled(true)
                videoBoundsInWindow?.takeIf { !it.isEmpty }?.let { rect ->
                    builder.setSourceRectHint(rect)
                }
                PictureInPictureCompat.setParamsSafe(activity, builder.build())
            }
        }
    }
    var fillFullscreen by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var showUnlockHint by remember { mutableStateOf(false) }
    var activeSheetPage by remember { mutableStateOf(PlayerSheetPage.NONE) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var lastLoadedVideoId by remember { mutableStateOf<String?>(null) }
    var isUsingDashMpd by remember { mutableStateOf(false) }

    val latestVideoId by rememberUpdatedState(video.id)
    val latestAutoplay by rememberUpdatedState(state.autoplayEnabled)
    val latestLoop by rememberUpdatedState(state.loopVideo)
    val latestOnPlayNext by rememberUpdatedState(onPlayNext)

    // Stable Volume (Android LoudnessEnhancer attached to ExoPlayer audio session)
    DisposableEffect(exoPlayer, state.stableVolume) {
        var enhancer: LoudnessEnhancer? = null
        if (state.stableVolume) {
            try {
                val sessionId = exoPlayer.audioSessionId
                if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId != 0) {
                    enhancer = LoudnessEnhancer(sessionId).apply {
                        setTargetGain(280)
                        enabled = true
                    }
                }
            } catch (_: Throwable) {
            }
        }
        onDispose {
            try {
                enhancer?.enabled = false
                enhancer?.release()
            } catch (_: Throwable) {
            }
        }
    }

    // Sleep timer countdown
    LaunchedEffect(state.sleepTimerMinutes) {
        val mins = state.sleepTimerMinutes ?: return@LaunchedEffect
        delay(mins * 60_000L)
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            onTogglePlayPause()
        }
        onSetSleepTimer(null)
    }

    // Listener for first frame, video aspect ratio, buffering, ended, and error reporting
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                Log.i(PLAYER_TAG, "FIRST_FRAME_RENDERED videoId=$latestVideoId")
                isVideoReady = true
                isBuffering = false
                playerError = null
            }

            override fun onTracksChanged(tracks: Tracks) {
                val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
                if (videoGroups.isNotEmpty() && videoGroups.none { it.isSupported } && !forceSafeFallback) {
                    Log.w(PLAYER_TAG, "UNSUPPORTED_VIDEO_TRACK videoId=$latestVideoId -> falling back to safe 1080p/HLS")
                    forceSafeFallback = true
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidthPx = videoSize.width
                    videoHeightPx = videoSize.height
                    val ar = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                    val vf = exoPlayer.videoFormat
                    val fps = vf?.frameRate?.takeIf { it > 0f } ?: selectedQualityFps.toFloat()
                    if (fps > 0f) videoFps = fps
                    vf?.let {
                        activeVideoCodec = it.codecs?.takeIf { c -> c.isNotBlank() }
                            ?: it.sampleMimeType?.substringAfter("/") ?: activeVideoCodec
                        if (it.bitrate > 0) activeVideoBitrateBps = it.bitrate
                        activeColorTransfer = it.colorInfo?.colorTransfer ?: Format.NO_VALUE
                    }
                    if (ar in 0.4f..3.2f) {
                        videoAspectRatio = ar
                        Log.i(PLAYER_TAG, "VIDEO_SIZE ${videoSize.width}x${videoSize.height} ar=$ar fps=$fps codec=$activeVideoCodec colorTransfer=$activeColorTransfer")
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                Log.i(PLAYER_TAG, "STATE=$playbackState pos=${exoPlayer.currentPosition}ms")
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    if (exoPlayer.duration > 0) liveDurationMs = exoPlayer.duration
                }
                if (playbackState == Player.STATE_ENDED && !latestLoop && latestAutoplay) {
                    latestOnPlayNext()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(PLAYER_TAG, "PLAYER_ERROR: ${error.errorCodeName} - ${error.message}", error)
                if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
                    httpRetryAttemptedForId != video.id
                ) {
                    httpRetryAttemptedForId = video.id
                    Log.i(PLAYER_TAG, "Auto-recovering from HTTP status error by refreshing stream for ${video.id}")
                    isBuffering = true
                    playerError = null
                    onRetryStream()
                    return
                }
                isBuffering = false
                playerError = "Playback interrupted (${error.errorCodeName}). Tap to retry."
            }
        }
        val analyticsListener = object : AnalyticsListener {
            override fun onVideoInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?
            ) {
                activeVideoCodec = format.codecs?.takeIf { it.isNotBlank() }
                    ?: format.sampleMimeType?.substringAfter("/") ?: activeVideoCodec
                if (format.bitrate > 0) activeVideoBitrateBps = format.bitrate
                if (format.frameRate > 0f) videoFps = format.frameRate
                activeColorTransfer = format.colorInfo?.colorTransfer ?: Format.NO_VALUE
            }

            override fun onDroppedVideoFrames(
                eventTime: AnalyticsListener.EventTime,
                droppedFrames: Int,
                elapsedMs: Long
            ) {
                droppedFramesTotal += droppedFrames
            }
        }
        exoPlayer.addListener(listener)
        exoPlayer.addAnalyticsListener(analyticsListener)
        onDispose {
            VeloTubePlayerHost.persistCurrentPosition(exoPlayer)
            exoPlayer.removeListener(listener)
            exoPlayer.removeAnalyticsListener(analyticsListener)
        }
    }

    // Load or switch media source when ExtractedPlayback, quality, or audio track changes
    val playback = state.extractedPlayback
    LaunchedEffect(
        playback?.videoId,
        playback?.engineName,
        state.selectedQualityId,
        state.selectedAudioTrackId,
        state.settings.preferredVideoCodec,
        forceSafeFallback
    ) {
        if (playback == null) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            isVideoReady = false
            isBuffering = state.isLoadingStream
            return@LaunchedEffect
        }

        val isSameVideo = lastLoadedVideoId == playback.videoId
        val selectedQualityForFastSwitch = playback.videoQualities.firstOrNull { it.id == state.selectedQualityId }
        if (isSameVideo && isUsingDashMpd && !forceSafeFallback && state.selectedAudioTrackId == null) {
            val selector = VeloTubePlayerHost.getTrackSelector()
            if (selector != null && (selectedQualityForFastSwitch == null || (selectedQualityForFastSwitch.initEnd > 0L && selectedQualityForFastSwitch.indexEnd > 0L))) {
                selectedQualityFps = selectedQualityForFastSwitch?.fps ?: selectedQualityFps
                selector.applyDashVideoConstraint(
                    maxHeight = selectedQualityForFastSwitch?.height,
                    preferredMimeType = selectedQualityForFastSwitch?.mimeType?.takeIf { it.isNotBlank() }
                )
                Log.i(PLAYER_TAG, "Instant DASH track switch -> ${selectedQualityForFastSwitch?.label ?: "Auto ABR"}")
                return@LaunchedEffect
            }
        }

        val resumePosMs = if (isSameVideo && exoPlayer.currentPosition > 0L) {
            exoPlayer.currentPosition
        } else {
            VeloTubeLocalStore.getWatchPositionMs(playback.videoId)
        }
        lastLoadedVideoId = playback.videoId
        VeloTubePlayerHost.currentVideoId = playback.videoId

        playerError = null
        isBuffering = true
        if (resumePosMs == 0L) isVideoReady = false

        val dataSourceFactory: DataSource.Factory = if (playback.engineName == "InnerTube Fallback") {
            ChunkedYouTubeDataSource.Factory(playback.userAgent)
        } else {
            val headers = mapOf(
                "Origin" to "https://www.youtube.com",
                "Referer" to "https://www.youtube.com/"
            )
            val upstreamFactory = OkHttpDataSource.Factory(NewPipeEngine.sharedOkHttpClient)
                .setUserAgent(playback.userAgent)
                .setDefaultRequestProperties(headers)
            VeloTubeMediaCache.cacheDataSourceFactory(context, YouTubeRangeDataSource.Factory(upstreamFactory))
        }

        val codecPref = state.settings.preferredVideoCodec
        val useAdaptiveHls = (forceSafeFallback && !playback.hlsUrl.isNullOrBlank()) ||
            (playback.videoQualities.isEmpty() && !playback.hlsUrl.isNullOrBlank())
        val mediaMeta = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(channel?.name ?: "YouTube")
            .apply {
                video.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        val mediaSource = if (useAdaptiveHls) {
            Log.i(PLAYER_TAG, "Loading HLS stream engine=${playback.engineName} id=${playback.videoId} fallback=$forceSafeFallback")
            val item = MediaItem.Builder()
                .setUri(playback.hlsUrl!!)
                .setMediaMetadata(mediaMeta)
                .build()
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(item)
        } else {
            val selectedQuality = if (forceSafeFallback) {
                playback.videoQualities.firstOrNull { !it.isHdr && it.height <= 1080 && it.codecFamily != "AV1" }
                    ?: playback.videoQualities.firstOrNull { !it.isHdr && it.height <= 1080 }
                    ?: playback.defaultQualityFor(codecPref.name)
            } else {
                playback.videoQualities.firstOrNull { it.id == state.selectedQualityId }
                    ?: playback.defaultQualityFor(codecPref.name)
            }
            val selectedAudio = playback.audioTracks.firstOrNull { it.id == state.selectedAudioTrackId }
                ?: playback.defaultAudio

            if (selectedQuality == null) {
                playerError = "No playable video stream found."
                isBuffering = false
                return@LaunchedEffect
            }

            selectedQualityFps = selectedQuality.fps
            Log.i(
                PLAYER_TAG,
                "Loading ${selectedQuality.label} (${selectedQuality.codec}, hdr=${selectedQuality.isHdr}, muxed=${selectedQuality.isMuxed}) engine=${playback.engineName}"
            )
            val supportsHdrDisplay = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                (context.display?.isHdr ?: true)
            val dashSource = if (!forceSafeFallback && state.selectedAudioTrackId == null && !selectedQuality.isMuxed) {
                DashManifestBuilder.buildDashMediaSourceOrNull(
                    videoId = playback.videoId,
                    durationSec = playback.durationSec,
                    videoQualities = playback.videoQualities,
                    audioTracks = playback.audioTracks,
                    dataSourceFactory = dataSourceFactory,
                    mediaMetadata = mediaMeta,
                    supportsHdr = supportsHdrDisplay
                )
            } else null

            if (dashSource != null) {
                isUsingDashMpd = true
                VeloTubePlayerHost.getTrackSelector()?.applyDashVideoConstraint(
                    maxHeight = if (state.selectedQualityId != null) selectedQuality.height else null,
                    preferredMimeType = if (state.selectedQualityId != null) selectedQuality.mimeType.takeIf { it.isNotBlank() } else null
                )
                Log.i(PLAYER_TAG, "Loading client-side DASH MPD (${playback.videoQualities.size} video, ${playback.audioTracks.size} audio) target=${selectedQuality.label}")
                dashSource
            } else {
                isUsingDashMpd = false
                VeloTubePlayerHost.getTrackSelector()?.applyDashVideoConstraint(null, null)
                val videoItem = MediaItem.Builder()
                    .setUri(selectedQuality.url)
                    .setMediaMetadata(mediaMeta)
                    .build()
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(videoItem)

                if (selectedQuality.isMuxed || selectedAudio == null) {
                    videoSource
                } else {
                    val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                        .createMediaSource(MediaItem.fromUri(selectedAudio.url))
                    MergingMediaSource(true, videoSource, audioSource)
                }
            }
        }

        if (resumePosMs > 0L) {
            exoPlayer.setMediaSource(mediaSource, resumePosMs)
        } else {
            exoPlayer.setMediaSource(mediaSource)
        }
        exoPlayer.prepare()
        exoPlayer.setPlaybackSpeed(state.playbackSpeed)
        exoPlayer.repeatMode = if (state.loopVideo) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exoPlayer.playWhenReady = state.isPlaying
        if (state.isPlaying) VeloTubePlayerHost.ensureServiceStarted(context)
    }

    SideEffect {
        if (exoPlayer.playWhenReady != state.isPlaying) {
            exoPlayer.playWhenReady = state.isPlaying
            if (state.isPlaying) VeloTubePlayerHost.ensureServiceStarted(context)
        }
        val desiredSpeed = if (isBoost2xActive) 2.0f else state.playbackSpeed
        if (exoPlayer.playbackParameters.speed != desiredSpeed) {
            exoPlayer.setPlaybackSpeed(desiredSpeed)
        }
        val targetRepeatMode = if (state.loopVideo) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        if (exoPlayer.repeatMode != targetRepeatMode) {
            exoPlayer.repeatMode = targetRepeatMode
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    val latestControlsVisible by rememberUpdatedState(controlsVisible)
    val latestStatsVisible by rememberUpdatedState(state.statsForNerds)
    val latestIsScrubbing by rememberUpdatedState(isScrubbing)
    val latestCaptionsEnabled by rememberUpdatedState(state.captionsEnabled)
    val latestSponsorAutoSkip by rememberUpdatedState(state.settings.sponsorBlockAutoSkip)
    val latestSponsorSegments by rememberUpdatedState(sponsorSegments)

    // Immediately sync UI timestamp when controls or Stats for nerds become visible
    LaunchedEffect(controlsVisible, state.statsForNerds) {
        if (controlsVisible || state.statsForNerds) {
            livePositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val d = exoPlayer.duration
            if (d > 0L) liveDurationMs = d
        }
    }

    // Periodic progress ticker: zero Compose state writes when controls & stats are hidden!
    LaunchedEffect(video.id, playback?.videoId) {
        var tickCount = 0
        while (true) {
            delay(250L)
            if (playback != null) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.takeIf { it > 0L } ?: (video.durationSec * 1000L)
                if (latestControlsVisible || latestStatsVisible || latestIsScrubbing || latestCaptionsEnabled) {
                    livePositionMs = pos
                    liveDurationMs = dur
                }
                if (dur > 0L && exoPlayer.isPlaying) {
                    if (tickCount % 12 == 0) {
                        onLiveProgress(video.id, (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                    }
                    // SponsorBlock auto-skip
                    if (latestSponsorAutoSkip && !latestIsScrubbing && latestSponsorSegments.isNotEmpty()) {
                        val posSec = pos / 1000f
                        val activeSeg = latestSponsorSegments.firstOrNull { seg ->
                            seg.uuid !in skippedSegmentIds && posSec >= seg.startSec && posSec < seg.endSec - 0.5f
                        }
                        if (activeSeg != null) {
                            skippedSegmentIds = skippedSegmentIds + activeSeg.uuid
                            exoPlayer.seekTo((activeSeg.endSec * 1000f).toLong())
                            skippedBannerSegment = activeSeg
                            Log.i(PLAYER_TAG, "SPONSORBLOCK_SKIP ${activeSeg.category} ${activeSeg.startSec}s->${activeSeg.endSec}s")
                        }
                    }
                    // Self-healing guard: never stay stuck on thumbnail/spinner while audio is playing
                    if (!isVideoReady && pos > 1_200L) {
                        val vs = exoPlayer.videoSize
                        if (vs.width > 0 && vs.height > 0) {
                            videoWidthPx = vs.width
                            videoHeightPx = vs.height
                            isVideoReady = true
                            isBuffering = false
                        } else if (pos > 2_500L && !forceSafeFallback) {
                            Log.w(PLAYER_TAG, "AUTO_FALLBACK_NO_VIDEO videoId=${video.id} pos=${pos}ms")
                            forceSafeFallback = true
                        }
                    }
                }
                tickCount++
                if (tickCount % 8 == 0 && exoPlayer.isPlaying) {
                    Log.i(PLAYER_TAG, "PLAYBACK_TICK pos=${pos}ms dur=${dur}ms playing=${exoPlayer.isPlaying}")
                }
            }
        }
    }

    // Seamless integer-multiple display refresh rate matching (24/25/30/50/60fps -> exact multiple Hz)
    DisposableEffect(
        activity,
        videoFps,
        selectedQualityFps,
        state.isPlaying,
        state.isFullscreen,
        controlsVisible,
        state.settings.matchDisplayRefreshRate,
    ) {
        val enabled = state.settings.matchDisplayRefreshRate
        exoPlayer.videoChangeFrameRateStrategy = if (enabled) {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        } else {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }
        val window = activity?.window
        val effectiveFps = videoFps.takeIf { it > 1f } ?: selectedQualityFps.toFloat()

        if (window != null) {
            val targetHz = if (enabled && state.isPlaying && effectiveFps >= 15f) {
                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.display
                } else {
                    @Suppress("DEPRECATION")
                    activity.windowManager.defaultDisplay
                }
                val currentMode = display?.mode
                val supportedRates = display?.supportedModes
                    ?.filter {
                        currentMode == null ||
                            (it.physicalWidth == currentMode.physicalWidth &&
                                it.physicalHeight == currentMode.physicalHeight)
                    }
                    ?.map { it.refreshRate }
                    ?.distinct()
                    ?.sorted()
                    .orEmpty()

                val integerMultiples = supportedRates.filter { hz ->
                    val mult = kotlin.math.round(hz / effectiveFps)
                    mult >= 1f && kotlin.math.abs(hz - mult * effectiveFps) <= 0.45f
                }

                // Fullscreen with hidden controls: lowest integer multiple >= 48Hz (e.g. 60fps->60Hz, 30fps->60Hz, 24fps->48/96/120Hz)
                // Portrait or visible UI controls: highest integer multiple (e.g. 120Hz) for smooth scrolling/gestures
                val chosen = if (state.isFullscreen && !controlsVisible) {
                    integerMultiples.firstOrNull { it >= 48f } ?: integerMultiples.firstOrNull() ?: 0f
                } else {
                    integerMultiples.lastOrNull() ?: 0f
                }
                Log.i(
                    PLAYER_TAG,
                    "CADENCE_SYNC enabled=$enabled videoFps=$effectiveFps fullscreen=${state.isFullscreen} controls=$controlsVisible supportedHz=$supportedRates targetHz=$chosen"
                )
                chosen
            } else {
                0f
            }

            val lp = window.attributes
            if (lp.preferredRefreshRate != targetHz) {
                lp.preferredRefreshRate = targetHz
                window.attributes = lp
            }

        }
        onDispose {
            if (window != null && window.attributes.preferredRefreshRate != 0f) {
                val lp = window.attributes
                lp.preferredRefreshRate = 0f
                window.attributes = lp
            }

        }
    }

    // Orientation + immersive system bars in fullscreen
    DisposableEffect(state.isFullscreen, activity) {
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            if (state.isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (activity != null && state.isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val haptics = LocalHapticFeedback.current
    // Fluid, effortless iOS/YouTube-style springs (responsive glide, zero stiff robotic snap)
    val snappyUiSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 580f) }
    val flingSpring = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 380f) }

    // Smooth snappy entrance when opening the player overlay
    val entryProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entryProgress.animateTo(1f, animationSpec = snappyUiSpring)
    }

    // 1:1 finger-tracked morphing progress: 0f = Expanded Watch, 1f = Floating 16:9 PiP
    val collapseProgress = remember { Animatable(if (state.isPlayerExpanded) 0f else 1f) }
    var gestureTarget by remember { mutableStateOf<Float?>(null) }
    // 1:1 visual pull indicator: 0f = idle, 0f..1f = swiping UP to enter fullscreen OR swiping DOWN to exit fullscreen
    val fullscreenDragProgress = remember { Animatable(0f) }
    var isDraggingForFullscreen by remember { mutableStateOf(false) }
    var fullscreenThresholdCrossed by remember { mutableStateOf(false) }

    // Unified screen-space PiP position (free-Y edge-docked like native Android/YouTube PiP, zero-teleport handoff)
    val pipPosX = remember { Animatable(Float.NaN) }
    val pipPosY = remember { Animatable(Float.NaN) }
    var isDraggingPip by remember { mutableStateOf(false) }
    var dragPosX by remember { mutableFloatStateOf(0f) }
    var dragPosY by remember { mutableFloatStateOf(0f) }
    var isDraggingCollapse by remember { mutableStateOf(false) }
    var liveCollapseProgress by remember { mutableFloatStateOf(0f) }
    var pipControlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(state.isPlayerExpanded, state.isFullscreen) {
        val target = if (state.isPlayerExpanded || state.isFullscreen) 0f else 1f
        if (target == 1f) pipControlsVisible = true
        // Never clobber an in-flight velocity-carried gesture spring!
        if (gestureTarget == target) {
            gestureTarget = null
        } else {
            collapseProgress.animateTo(target, animationSpec = snappyUiSpring)
        }
    }

    LaunchedEffect(pipControlsVisible, state.isPlaying, state.isPlayerExpanded) {
        if (!state.isPlayerExpanded && pipControlsVisible && state.isPlaying) {
            delay(2_200L)
            pipControlsVisible = false
        }
    }

    var doubleTapFeedback by remember { mutableStateOf<String?>(null) }

    val isAnyOverlayOpen = activeSheetPage != PlayerSheetPage.NONE || showCommentsSheet || showChaptersSheet
    LaunchedEffect(controlsVisible, state.isPlaying, isScreenLocked, isScrubbing, isAnyOverlayOpen) {
        if (controlsVisible && state.isPlaying && !isScreenLocked && !isScrubbing && !isAnyOverlayOpen) {
            delay(3_200L)
            controlsVisible = false
        }
    }

    LaunchedEffect(showUnlockHint) {
        if (showUnlockHint) {
            delay(2_200L)
            showUnlockHint = false
        }
    }

    LaunchedEffect(doubleTapFeedback) {
        if (doubleTapFeedback != null) {
            delay(650L)
            doubleTapFeedback = null
        }
    }

    val isCollapsed by remember {
        derivedStateOf { !isDraggingCollapse && !collapseProgress.isRunning && collapseProgress.value >= 0.99f }
    }
    val isPipPhase by remember {
        derivedStateOf { (if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value) > 0.5f }
    }
    val isExpandedPhase by remember {
        derivedStateOf { (if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value) < 0.25f }
    }
    val progress = if (liveDurationMs > 0L) {
        (livePositionMs.toFloat() / liveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        video.initialProgress
    }
    val currentTimeSec = (livePositionMs / 1000L).toInt()
    val totalDurationSec = (liveDurationMs / 1000L).toInt().coerceAtLeast(video.durationSec)
    val currentChapter = remember(playback?.chapters, currentTimeSec) {
        playback?.chapters
            ?.lastOrNull { it.startSeconds <= currentTimeSec }
    }

    // Active quality display label for Settings sheet
    val activeQualitySummary = remember(playback, state.selectedQualityId, videoHeightPx) {
        val selected = playback?.videoQualities?.firstOrNull { it.id == state.selectedQualityId }
        when {
            selected != null -> selected.label
            videoHeightPx > 0 -> "Auto (${videoHeightPx}p)"
            playback?.defaultQuality != null -> "Auto (${playback.defaultQuality!!.label})"
            else -> "Auto"
        }
    }

    val activeAudioSummary = remember(playback, state.selectedAudioTrackId) {
        playback?.audioTracks?.firstOrNull { it.id == state.selectedAudioTrackId }?.label
            ?: playback?.defaultAudio?.label
            ?: "Original"
    }

    // Ensure proper Material 3 Expressive dark/light content color throughout the entire overlay!
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val screenW = maxWidth
            val screenH = maxHeight
            val sysBarsPadding = WindowInsets.systemBars.asPaddingValues()
            val statusBarTop = sysBarsPadding.calculateTopPadding()
            val navBarBottom = sysBarsPadding.calculateBottomPadding()
            // entryProgress.value read strictly inside graphicsLayer/offset lambdas (zero recomposition during open)

            val effectiveFullscreen = state.isFullscreen || isInSystemPip
            // Expanded 16:9 top player dimensions
            val expandedPlayerW = screenW
            val expandedPlayerH = if (effectiveFullscreen) screenH else screenW * (9f / 16f)
            val expandedPlayerY = if (effectiveFullscreen) 0.dp else statusBarTop

            // Uniform-scale PiP card (scaleX == scaleY -> zero video stretching)
            val pipW = 196.dp
            val expandedPlayerWPx = with(density) { expandedPlayerW.toPx().coerceAtLeast(1f) }
            val expandedPlayerHPx = with(density) { expandedPlayerH.toPx().coerceAtLeast(1f) }
            val expandedPlayerYPx = with(density) { expandedPlayerY.toPx() }
            val pipWPx = with(density) { pipW.toPx() }
            val pipScale = (pipWPx / expandedPlayerWPx).coerceIn(0.25f, 1f)
            val pipH = expandedPlayerH * pipScale
            val pipHPx = expandedPlayerHPx * pipScale
            val pipMarginH = 12.dp
            val pipTopY = statusBarTop + 16.dp
            val pipBottomY = (screenH - pipH - navBarBottom - 76.dp).coerceAtLeast(pipTopY)
            val pipStartX = pipMarginH
            val pipEndX = (screenW - pipW - pipMarginH).coerceAtLeast(pipStartX)
            val dragRangePx = with(density) { (pipBottomY - expandedPlayerY).toPx().coerceAtLeast(240f) }
            val pipStartXPx = with(density) { pipStartX.toPx() }
            val pipEndXPx = with(density) { pipEndX.toPx() }
            val pipTopYPx = with(density) { pipTopY.toPx() }
            val pipBottomYPx = with(density) { pipBottomY.toPx() }
            val entryRisePx = with(density) { 24.dp.toPx() }

            // 1. Expanded Watch background + scrollable metadata (fades out cleanly as player morphs to PiP)
            if (!effectiveFullscreen && !isCollapsed) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val e = entryProgress.value.coerceIn(0f, 1f)
                            val prog = if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value
                            alpha = ((1f - prog * 1.15f) * e).coerceIn(0f, 1f)
                            translationY = (1f - e) * entryRisePx
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Twine-style dynamic ambient backdrop bleeding edge-to-edge under transparent status bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(expandedPlayerH + statusBarTop + 180.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            dynamicAmbient.copy(alpha = if (state.ambientMode) 0.44f else 0.22f),
                                            dynamicAmbient.copy(alpha = if (state.ambientMode) 0.16f else 0.06f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(expandedPlayerH))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = (if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value) * 90f
                                    }
                            ) {
                            WatchMetadataContent(
                                state = state,
                                video = if (!deArrowTitle.isNullOrBlank()) video.copy(title = deArrowTitle!!) else video,
                                channel = channel,
                                activeQualityLabel = activeQualitySummary,
                                dynamicAccent = dynamicAccent,
                                onOpenChannel = onOpenChannel,
                                onToggleSubscribe = onToggleSubscribe,
                                onToggleLike = onToggleLike,
                                onToggleDislike = onToggleDislike,
                                onToggleWatchLater = onToggleWatchLater,
                                onOpenPlaylistMenu = onOpenPlaylistMenu,
                                onShareVideo = onShareVideo,
                                onCastClick = onCastClick,
                                onOpenComments = {
                                    showChaptersSheet = false
                                    showCommentsSheet = true
                                },
                                onOpenVideo = onOpenVideo,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (showCommentsSheet && !state.isFullscreen) {
                                val comments = state.commentsByVideoId[video.id].orEmpty()
                                DockedCommentsPanel(
                                    comments = comments,
                                    onDismiss = { showCommentsSheet = false },
                                    onAddComment = { text -> onAddComment(video.id, text) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (showChaptersSheet && !state.isFullscreen) {
                                DockedChaptersPanel(
                                    video = video,
                                    playback = playback,
                                    currentTimeSec = currentTimeSec,
                                    onDismiss = { showChaptersSheet = false },
                                    onSelectChapter = { sec ->
                                        exoPlayer.seekTo(sec * 1000L)
                                        showChaptersSheet = false
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            }
                        }
                    }
                }
            }

            // 2. The SINGLE persistent Video Texture container — 100% GPU-driven morph + fluid 4-corner PiP
            val pipShadowMaxPx = with(density) { 14.dp.toPx() }
            val pipCornerShape = remember { RoundedCornerShape(12.dp) }
            Box(
                modifier = Modifier
                    .width(if (effectiveFullscreen) screenW else expandedPlayerW)
                    .height(if (effectiveFullscreen) screenH else expandedPlayerH)
                    .onGloballyPositioned { coords ->
                        if (!isInSystemPip) {
                            val b = coords.boundsInWindow()
                            val rect = android.graphics.Rect(
                                b.left.roundToInt(),
                                b.top.roundToInt(),
                                b.right.roundToInt(),
                                b.bottom.roundToInt()
                            )
                            if (rect != videoBoundsInWindow && !rect.isEmpty) {
                                videoBoundsInWindow = rect
                            }
                        }
                    }
                    .graphicsLayer {
                        val e = entryProgress.value.coerceIn(0f, 1f)
                        val prog = if (effectiveFullscreen) {
                            0f
                        } else {
                            (if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value).coerceIn(0f, 1f)
                        }
                        val curPipX = if (isDraggingPip) {
                            dragPosX
                        } else if (pipPosX.value.isNaN()) {
                            pipEndXPx
                        } else {
                            pipPosX.value
                        }
                        val curPipY = if (isDraggingPip) {
                            dragPosY
                        } else if (pipPosY.value.isNaN()) {
                            pipBottomYPx
                        } else {
                            pipPosY.value
                        }
                        val fs = fullscreenDragProgress.value.coerceIn(0f, 1f)
                        val fsScale = if (state.isFullscreen) {
                            1f - (0.08f * fs)
                        } else {
                            1f + (0.04f * fs)
                        }
                        val fsTransY = if (state.isFullscreen) {
                            fs * 72f
                        } else {
                            -fs * 18f
                        }
                        transformOrigin = TransformOrigin(0f, 0f)
                        val entryScale = 0.985f + (0.015f * e)
                        val uniformScale = (1f + (pipScale - 1f) * prog) * entryScale * fsScale
                        scaleX = uniformScale
                        scaleY = uniformScale
                        translationX = if (effectiveFullscreen) 0f else curPipX * prog
                        translationY = if (effectiveFullscreen) {
                            fsTransY
                        } else {
                            expandedPlayerYPx + (curPipY - expandedPlayerYPx) * prog +
                                ((1f - e) * entryRisePx) + fsTransY
                        }
                        alpha = e
                        shadowElevation = if (effectiveFullscreen) 0f else pipShadowMaxPx * prog
                        if (!effectiveFullscreen && prog > 0.02f) {
                            shape = pipCornerShape
                            clip = true
                        } else {
                            clip = false
                        }
                    }
                    .background(Color.Black)
                    .pointerInput(state.isFullscreen, state.isPlayerExpanded, isScreenLocked) {
                        if (!state.isPlayerExpanded && !state.isFullscreen) {
                            // True screen-space 2D PiP drag with real flick velocity, free-Y edge-docking & zero-teleport handoff
                            val tracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                    val startX = if (pipPosX.value.isNaN()) pipEndXPx else pipPosX.value
                                    val startY = if (pipPosY.value.isNaN()) pipBottomYPx else pipPosY.value
                                    dragPosX = startX
                                    dragPosY = startY
                                    isDraggingPip = true
                                    pipControlsVisible = true
                                    scope.launch {
                                        pipPosX.stop()
                                        pipPosY.stop()
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x * pipScale
                                    val dy = dragAmount.y * pipScale
                                    // Gentle rubber-band past left/right/top bounds while keeping pull-down-to-dismiss natural
                                    val nextX = dragPosX + dx
                                    val nextY = dragPosY + dy
                                    dragPosX = when {
                                        nextX < pipStartXPx -> dragPosX + dx * 0.35f
                                        nextX > pipEndXPx -> dragPosX + dx * 0.35f
                                        else -> nextX
                                    }
                                    dragPosY = when {
                                        nextY < pipTopYPx -> dragPosY + dy * 0.35f
                                        else -> nextY
                                    }
                                    tracker.addPosition(change.uptimeMillis, Offset(dragPosX, dragPosY))
                                },
                                onDragEnd = {
                                    val vel = tracker.calculateVelocity()
                                    val curX = dragPosX
                                    val curY = dragPosY
                                    val projX = curX + projectMomentum(vel.x)
                                    val projY = curY + projectMomentum(vel.y)

                                    if (projY > pipBottomYPx + 150f && vel.y > 380f) {
                                        isDraggingPip = false
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        exoPlayer.pause()
                                        exoPlayer.stop()
                                        onDismiss()
                                        return@detectDragGestures
                                    }

                                    // Snap horizontally to left/right edge, glide freely to any Y height within safe bounds
                                    val midX = (pipStartXPx + pipEndXPx) / 2f
                                    val targetX = if (projX < midX) pipStartXPx else pipEndXPx
                                    val targetY = projY.coerceIn(pipTopYPx, pipBottomYPx)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        pipPosX.snapTo(curX)
                                        pipPosY.snapTo(curY)
                                        isDraggingPip = false
                                        launch {
                                            pipPosX.animateTo(
                                                targetValue = targetX,
                                                initialVelocity = vel.x,
                                                animationSpec = flingSpring
                                            )
                                        }
                                        launch {
                                            pipPosY.animateTo(
                                                targetValue = targetY,
                                                initialVelocity = vel.y,
                                                animationSpec = flingSpring
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    val curX = dragPosX
                                    val curY = dragPosY
                                    val midX = (pipStartXPx + pipEndXPx) / 2f
                                    val targetX = if (curX < midX) pipStartXPx else pipEndXPx
                                    val targetY = curY.coerceIn(pipTopYPx, pipBottomYPx)
                                    scope.launch {
                                        pipPosX.snapTo(curX)
                                        pipPosY.snapTo(curY)
                                        isDraggingPip = false
                                        launch { pipPosX.animateTo(targetX, animationSpec = snappyUiSpring) }
                                        launch { pipPosY.animateTo(targetY, animationSpec = snappyUiSpring) }
                                    }
                                }
                            )
                        } else {
                            // Expanded / Fullscreen vertical gesture with true screen-space 1:1 tracking & real VelocityTracker
                            val tracker = VelocityTracker()
                            var screenDragY = 0f
                            var startCollapse = 0f
                            var edgeZone = 0 // 0 = center, -1 = left (brightness), +1 = right (volume)
                            var startBrightness = 0.5f
                            var startVolume = 0.5f
                            val fsPullRangePx = with(density) { 115.dp.toPx() }
                            val edgeRangePx = with(density) { 210.dp.toPx() }
                            detectVerticalDragGestures(
                                onDragStart = { startOffset ->
                                    tracker.resetTracking()
                                    screenDragY = 0f
                                    startCollapse = collapseProgress.value
                                    isDraggingCollapse = false
                                    fullscreenThresholdCrossed = false
                                    isDraggingForFullscreen = false
                                    edgeZone = if (state.isFullscreen && !isScreenLocked && !isInSystemPip) {
                                        when {
                                            startOffset.x < size.width * 0.28f -> -1
                                            startOffset.x > size.width * 0.72f -> 1
                                            else -> 0
                                        }
                                    } else 0
                                    if (edgeZone == -1) {
                                        val cur = activity?.window?.attributes?.screenBrightness ?: -1f
                                        startBrightness = if (cur in 0f..1f) cur else 0.5f
                                        isEdgeOverlayRight = false
                                    } else if (edgeZone == 1) {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        startVolume = curVol.toFloat() / maxVol.toFloat()
                                        isEdgeOverlayRight = true
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (!isScreenLocked && !isInSystemPip) {
                                        val curProg = if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value
                                        val curScaleY = if (state.isFullscreen) 1f else 1f + (pipScale - 1f) * curProg
                                        val screenDeltaY = dragAmount * curScaleY
                                        screenDragY += screenDeltaY
                                        tracker.addPosition(change.uptimeMillis, Offset(0f, screenDragY))
                                        if (state.isFullscreen && edgeZone == -1) {
                                            val next = (startBrightness - screenDragY / edgeRangePx).coerceIn(0.02f, 1f)
                                            activity?.window?.let { win ->
                                                val lp = win.attributes
                                                lp.screenBrightness = next
                                                win.attributes = lp
                                            }
                                            edgeOverlayLabel = "Brightness"
                                            edgeOverlayFraction = next
                                        } else if (state.isFullscreen && edgeZone == 1) {
                                            val next = (startVolume - screenDragY / edgeRangePx).coerceIn(0f, 1f)
                                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            audioManager.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                (next * maxVol).roundToInt().coerceIn(0, maxVol),
                                                0
                                            )
                                            edgeOverlayLabel = "Volume"
                                            edgeOverlayFraction = next
                                        } else if (state.isFullscreen) {
                                            val pullDown = (screenDragY / fsPullRangePx).coerceIn(0f, 1f)
                                            isDraggingForFullscreen = pullDown > 0.04f
                                            if (pullDown >= 0.62f && !fullscreenThresholdCrossed) {
                                                fullscreenThresholdCrossed = true
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (pullDown < 0.55f && fullscreenThresholdCrossed) {
                                                fullscreenThresholdCrossed = false
                                            }
                                            scope.launch { fullscreenDragProgress.snapTo(pullDown) }
                                        } else if (screenDragY < 0f && !isDraggingCollapse && startCollapse <= 0.02f) {
                                            val pullUp = (-screenDragY / fsPullRangePx).coerceIn(0f, 1f)
                                            isDraggingForFullscreen = pullUp > 0.04f
                                            if (pullUp >= 0.62f && !fullscreenThresholdCrossed) {
                                                fullscreenThresholdCrossed = true
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (pullUp < 0.55f && fullscreenThresholdCrossed) {
                                                fullscreenThresholdCrossed = false
                                            }
                                            scope.launch { fullscreenDragProgress.snapTo(pullUp) }
                                        } else {
                                            if (isDraggingForFullscreen) {
                                                isDraggingForFullscreen = false
                                                scope.launch { fullscreenDragProgress.snapTo(0f) }
                                            }
                                            isDraggingCollapse = true
                                            liveCollapseProgress = (startCollapse + screenDragY / dragRangePx).coerceIn(0f, 1f)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (edgeZone != 0) {
                                        edgeZone = 0
                                        scope.launch {
                                            delay(650L)
                                            edgeOverlayLabel = null
                                        }
                                        return@detectVerticalDragGestures
                                    }
                                    val curProg = if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value
                                    val velY = tracker.calculateVelocity().y
                                    val normVel = (velY / dragRangePx).coerceIn(-8f, 8f)
                                    val projected = curProg + projectMomentum(velY) / dragRangePx
                                    val fsProgress = fullscreenDragProgress.value
                                    isDraggingForFullscreen = false
                                    fullscreenThresholdCrossed = false
                                    scope.launch { fullscreenDragProgress.animateTo(0f, animationSpec = snappyUiSpring) }

                                    if (isScreenLocked) {
                                        isDraggingCollapse = false
                                    } else if (state.isFullscreen) {
                                        isDraggingCollapse = false
                                        if (fsProgress >= 0.62f || velY > 700f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetFullscreen(false)
                                        }
                                    } else {
                                        when {
                                            (fsProgress >= 0.62f || velY < -780f) && curProg < 0.08f -> {
                                                isDraggingCollapse = false
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSetFullscreen(true)
                                            }
                                            projected > 0.34f || curProg > 0.26f || velY > 520f -> {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                gestureTarget = 1f
                                                scope.launch {
                                                    collapseProgress.snapTo(curProg)
                                                    isDraggingCollapse = false
                                                    collapseProgress.animateTo(1f, initialVelocity = normVel, animationSpec = flingSpring)
                                                }
                                                onMinimize()
                                            }
                                            else -> {
                                                scope.launch {
                                                    collapseProgress.snapTo(curProg)
                                                    isDraggingCollapse = false
                                                    collapseProgress.animateTo(0f, initialVelocity = normVel, animationSpec = flingSpring)
                                                }
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    val curProg = if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value
                                    isDraggingForFullscreen = false
                                    fullscreenThresholdCrossed = false
                                    scope.launch { fullscreenDragProgress.animateTo(0f, animationSpec = snappyUiSpring) }
                                    val target = if (state.isPlayerExpanded || state.isFullscreen) 0f else 1f
                                    scope.launch {
                                        collapseProgress.snapTo(curProg)
                                        isDraggingCollapse = false
                                        collapseProgress.animateTo(target, animationSpec = snappyUiSpring)
                                    }
                                }
                            )
                        }
                    }
                    // Dedicated 2-finger pinch-to-zoom (never conflicts with single-finger drag or 2x hold)
                    .pointerInput(video.id, state.isFullscreen, isScreenLocked) {
                        if (!state.isFullscreen || isScreenLocked) return@pointerInput
                        awaitEachGesture {
                            var cumulativeZoom = 1f
                            var handledPinch = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomDelta = event.calculateZoom()
                                    if (zoomDelta != 1f) {
                                        cumulativeZoom *= zoomDelta
                                        event.changes.forEach { it.consume() }
                                        if (!handledPinch && cumulativeZoom > 1.12f) {
                                            handledPinch = true
                                            if (!fillFullscreen) {
                                                fillFullscreen = true
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else if (!handledPinch && cumulativeZoom < 0.88f) {
                                            handledPinch = true
                                            if (fillFullscreen) {
                                                fillFullscreen = false
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                }
                                if (pressedCount == 0) break
                            }
                        }
                    }
                    // Stable Tap / Double-Tap / Hold-for-2x gesture (keys never churn mid-press)
                    .pointerInput(video.id) {
                        detectTapGestures(
                            onPress = {
                                val canBoost = !isPipPhase && !isScreenLocked && !isInSystemPip
                                var boostJob: kotlinx.coroutines.Job? = null
                                if (canBoost) {
                                    boostJob = scope.launch {
                                        delay(280L)
                                        isBoost2xActive = true
                                        exoPlayer.setPlaybackSpeed(2.0f)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    boostJob?.cancel()
                                    if (isBoost2xActive) {
                                        isBoost2xActive = false
                                        exoPlayer.setPlaybackSpeed(state.playbackSpeed)
                                    }
                                }
                            },
                            onTap = {
                                if (isPipPhase) {
                                    onExpand()
                                } else if (isScreenLocked) {
                                    showUnlockHint = true
                                } else if (activeSheetPage != PlayerSheetPage.NONE) {
                                    activeSheetPage = PlayerSheetPage.NONE
                                } else {
                                    controlsVisible = !controlsVisible
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isPipPhase || isScreenLocked) return@detectTapGestures
                                val isRight = offset.x > size.width / 2f
                                val deltaMs = if (isRight) 10_000L else -10_000L
                                val nextPos = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, liveDurationMs)
                                exoPlayer.seekTo(nextPos)
                                doubleTapFeedback = if (isRight) "+10s" else "-10s"
                            }
                        )
                    }
            ) {
                // Hardware SurfaceView (direct HWC scanout, eliminates TextureView 1080p60 frame drops) + smooth zoom scale
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val safeAr = videoAspectRatio.coerceIn(0.45f, 3.0f)
                    val containerAr = if ((if (effectiveFullscreen) screenH else expandedPlayerH).value > 0f) {
                        (if (effectiveFullscreen) screenW else expandedPlayerW).value / (if (effectiveFullscreen) screenH else expandedPlayerH).value
                    } else 16f / 9f
                    val targetFillScale = if (state.isFullscreen && fillFullscreen) {
                        if (containerAr > safeAr) (containerAr / safeAr).coerceIn(1f, 1.85f)
                        else (safeAr / containerAr).coerceIn(1f, 1.85f)
                    } else 1f
                    val animatedZoomScale by animateFloatAsState(
                        targetValue = targetFillScale,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "pinchZoomScale"
                    )
                    val videoModifier = if (containerAr > safeAr) {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(safeAr, matchHeightConstraintsFirst = true)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(safeAr, matchHeightConstraintsFirst = false)
                    }

                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).apply {
                                clipToOutline = true
                                exoPlayer.setVideoSurfaceView(this)
                            }
                        },
                        update = { sv ->
                            sv.scaleX = animatedZoomScale
                            sv.scaleY = animatedZoomScale
                        },
                        onReset = {},
                        onRelease = { sv ->
                            exoPlayer.clearVideoSurfaceView(sv)
                        },
                        modifier = videoModifier
                    )
                }

                // Thumbnail poster ONLY while waiting for first decoded frame
                if (!isVideoReady) {
                    VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                }

                // Buffering spinner
                if ((state.isLoadingStream || isBuffering) && playerError == null && state.streamError == null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (isVideoReady) 0.22f else 0.42f))
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(if (isPipPhase) 48.dp else 40.dp)
                        )
                    }
                }

                // Error retry banner
                val activeError = state.streamError ?: playerError
                if (activeError != null && !isPipPhase) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = activeError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            FilledTonalButton(onClick = onRetryStream) {
                                Text("Retry")
                            }
                        }
                    }
                }

                // 1:1 Interactive Swipe-Up / Swipe-Down Fullscreen Pill Indicator (matches YouTube)
                AnimatedVisibility(
                    visible = isDraggingForFullscreen && isExpandedPhase,
                    enter = fadeIn() + scaleIn(initialScale = 0.86f),
                    exit = fadeOut() + scaleOut(targetScale = 0.90f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                ) {
                    val ready = fullscreenThresholdCrossed
                    Surface(
                        color = if (ready) MaterialTheme.colorScheme.primaryContainer else Color.Black.copy(alpha = 0.78f),
                        contentColor = if (ready) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    state.isFullscreen && ready -> "Release to exit fullscreen"
                                    state.isFullscreen -> "Swipe down to exit"
                                    ready -> "Release for fullscreen"
                                    else -> "Swipe up for fullscreen"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                // Live Closed Captions overlay (WebVTT / YouTube timedtext)
                if (state.captionsEnabled && !isPipPhase && !isInSystemPip) {
                    val activeCaption = remember(captionCues, livePositionMs) {
                        CaptionEngine.activeCueAt(captionCues, livePositionMs)
                    }
                    if (!activeCaption.isNullOrBlank()) {
                        Surface(
                            color = Color(0xC809090B),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = 18.dp,
                                    end = 18.dp,
                                    bottom = if (controlsVisible) 58.dp else 14.dp
                                )
                        ) {
                            Text(
                                text = activeCaption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Double-tap seek feedback pill
                AnimatedVisibility(
                    visible = doubleTapFeedback != null && isExpandedPhase,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = doubleTapFeedback.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }

                // Hold-for-2x floating speed pill
                AnimatedVisibility(
                    visible = isBoost2xActive && !isInSystemPip && isExpandedPhase,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "2x  >>",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Fullscreen Brightness / Volume vertical pill indicator
                AnimatedVisibility(
                    visible = edgeOverlayLabel != null && state.isFullscreen && !isInSystemPip,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(if (isEdgeOverlayRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 24.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = edgeOverlayLabel.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Box(
                                contentAlignment = Alignment.BottomCenter,
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(edgeOverlayFraction.coerceIn(0f, 1f))
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                )
                            }
                            Text(
                                text = "${(edgeOverlayFraction * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }

                // SponsorBlock skipped pill with one-tap Undo
                AnimatedVisibility(
                    visible = skippedBannerSegment != null && !isInSystemPip && isExpandedPhase,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 52.dp)
                ) {
                    val seg = skippedBannerSegment
                    if (seg != null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    exoPlayer.seekTo((seg.startSec * 1000f).toLong())
                                    skippedBannerSegment = null
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(seg.barColor)
                                )
                                Text(
                                    text = "Skipped ${seg.displayLabel} · Undo",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Stats for nerds HUD (live exoPlayer.videoFormat + dropped frames + disk cache)
                if (state.statsForNerds && !isInSystemPip && isExpandedPhase) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 52.dp, start = 12.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            val selectedQ = playback?.videoQualities?.firstOrNull { it.id == state.selectedQualityId }
                                ?: playback?.defaultQuality
                            val realCodec = activeVideoCodec.ifBlank { selectedQ?.codec ?: "HLS" }
                            val hdrTag = when (activeColorTransfer) {
                                C.COLOR_TRANSFER_ST2084 -> "HDR10 (PQ)"
                                C.COLOR_TRANSFER_HLG -> "HLG"
                                else -> "SDR"
                            }
                            val bitrateLabel = if (activeVideoBitrateBps > 0) {
                                "%.1f Mbps".format(activeVideoBitrateBps / 1_000_000f)
                            } else "ABR"
                            val cacheMb = "%.1f MB".format(VeloTubeMediaCache.usedBytes(context) / (1024f * 1024f))
                            Text(
                                text = "ID: ${video.id} · ${playback?.engineName ?: "Loading"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White
                            )
                            Text(
                                text = "Video: ${videoWidthPx}x${videoHeightPx}${if (videoFps > 0f) " @ ${videoFps.roundToInt()}fps" else ""} · $realCodec · $hdrTag",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color(0xFF93C5FD)
                            )
                            Text(
                                text = "Bitrate: $bitrateLabel · Dropped: $droppedFramesTotal · Cache: $cacheMb",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color(0xFF86EFAC)
                            )
                            Text(
                                text = "Speed: ${if (isBoost2xActive) 2.0f else state.playbackSpeed}x · Pos: ${formatTime(currentTimeSec)} / ${formatTime(totalDurationSec)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Lock screen unlock pill
                if (isScreenLocked && isExpandedPhase) {
                    AnimatedVisibility(
                        visible = showUnlockHint,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp)
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                isScreenLocked = false
                                controlsVisible = true
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = VeloIcons.Lock,
                                    contentDescription = "Unlock screen",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Screen locked · Tap to unlock",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Expanded / Fullscreen YouTube-Aligned In-Player Controls
                if (isExpandedPhase && !isScreenLocked && !isInSystemPip) {
                    AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.65f),
                                            Color.Black.copy(alpha = 0.12f),
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        ) {
                            // TOP BAR: Minimize (left) | Autoplay toggle, Cast, CC, Settings gear ⚙ (right)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (state.isFullscreen) onSetFullscreen(false) else onMinimize()
                                    },
                                    modifier = Modifier.tactilePress(0.84f)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.KeyboardArrowDown,
                                        contentDescription = "Minimize player",
                                        tint = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Compact Autoplay pill switch (matches YouTube top bar!)
                                Surface(
                                    color = if (state.autoplayEnabled) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .tactilePress(0.86f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleAutoplay()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.autoplayEnabled) VeloIcons.PlayArrow else VeloIcons.Pause,
                                            contentDescription = "Autoplay",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                IconButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onCastClick() }, modifier = Modifier.tactilePress(0.84f)) {
                                    Icon(
                                        imageVector = VeloIcons.Cast,
                                        contentDescription = "Cast",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                IconButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleCaptions() }, modifier = Modifier.tactilePress(0.84f)) {
                                    Icon(
                                        imageVector = if (state.captionsEnabled) VeloIcons.ClosedCaption else VeloIcons.ClosedCaptionOff,
                                        contentDescription = "Captions",
                                        tint = if (state.captionsEnabled) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeSheetPage = PlayerSheetPage.MAIN
                                        },
                                        modifier = Modifier.tactilePress(0.84f)
                                    ) {
                                        Icon(
                                            imageVector = VeloIcons.Settings,
                                            contentDescription = "Player settings",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    if (activeSheetPage != PlayerSheetPage.NONE) {
                                        val isSubPage = activeSheetPage != PlayerSheetPage.MAIN
                                        val parentDim by animateFloatAsState(
                                            targetValue = if (isSubPage) 0.34f else 1f,
                                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                            label = "playerMenuDim"
                                        )
                                        Popup(
                                            alignment = Alignment.TopEnd,
                                            offset = IntOffset(0, with(density) { 44.dp.roundToPx() }),
                                            onDismissRequest = { activeSheetPage = PlayerSheetPage.NONE },
                                            properties = PopupProperties(focusable = true)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(238.dp)
                                                    .padding(end = 4.dp)
                                            ) {
                                                // Solid opaque parent card (ChatGPT style — never transparent)
                                                Surface(
                                                    shape = RoundedCornerShape(24.dp),
                                                    color = Color(0xFF1B1C20),
                                                    shadowElevation = 14.dp,
                                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .padding(vertical = 8.dp)
                                                            .graphicsLayer { alpha = parentDim }
                                                    ) {
                                                        val ccLabel = if (state.captionsEnabled) {
                                                            playback?.captions?.firstOrNull { it.id == state.selectedCaptionId }?.label ?: "On"
                                                        } else "Off"
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.Tune,
                                                            label = "Quality",
                                                            value = activeQualitySummary,
                                                            showChevron = true,
                                                            onClick = { activeSheetPage = PlayerSheetPage.QUALITY }
                                                        )
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.Speed,
                                                            label = "Playback speed",
                                                            value = if (state.playbackSpeed == 1.0f) "1x" else "${state.playbackSpeed}x",
                                                            showChevron = true,
                                                            onClick = { activeSheetPage = PlayerSheetPage.SPEED }
                                                        )
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.ClosedCaption,
                                                            label = "Captions",
                                                            value = ccLabel,
                                                            showChevron = true,
                                                            onClick = { activeSheetPage = PlayerSheetPage.CAPTIONS }
                                                        )
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.AudioTrack,
                                                            label = "Audio track",
                                                            value = activeAudioSummary,
                                                            showChevron = true,
                                                            onClick = { activeSheetPage = PlayerSheetPage.AUDIO }
                                                        )
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.Lock,
                                                            label = "Lock screen",
                                                            onClick = {
                                                                isScreenLocked = true
                                                                controlsVisible = false
                                                                showUnlockHint = true
                                                                activeSheetPage = PlayerSheetPage.NONE
                                                            }
                                                        )
                                                        HorizontalDivider(
                                                            color = Color.White.copy(alpha = 0.08f),
                                                            modifier = Modifier.padding(vertical = 4.dp)
                                                        )
                                                        ChatGptMenuRow(
                                                            icon = VeloIcons.Settings,
                                                            label = "More",
                                                            showChevron = true,
                                                            onClick = { activeSheetPage = PlayerSheetPage.MORE }
                                                        )
                                                    }
                                                }

                                                // Elevated ChatGPT-style sub-menu card overlapping lower half (zero LazyColumn!)
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isSubPage,
                                                    enter = scaleIn(
                                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                                        initialScale = 0.94f
                                                    ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                                                    exit = scaleOut(
                                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                                        targetScale = 0.94f
                                                    ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth()
                                                        .padding(top = 64.dp)
                                                ) {
                                                    val subTitle = when (activeSheetPage) {
                                                        PlayerSheetPage.QUALITY -> "Quality"
                                                        PlayerSheetPage.SPEED -> "Playback speed"
                                                        PlayerSheetPage.CAPTIONS -> "Captions"
                                                        PlayerSheetPage.AUDIO -> "Audio track"
                                                        PlayerSheetPage.MORE -> "More"
                                                        PlayerSheetPage.SLEEP_TIMER -> "Sleep timer"
                                                        PlayerSheetPage.CHAPTERS -> "Chapters"
                                                        PlayerSheetPage.MAIN, PlayerSheetPage.NONE -> ""
                                                    }
                                                    val subIcon = when (activeSheetPage) {
                                                        PlayerSheetPage.QUALITY -> VeloIcons.Tune
                                                        PlayerSheetPage.SPEED -> VeloIcons.Speed
                                                        PlayerSheetPage.CAPTIONS -> VeloIcons.ClosedCaption
                                                        PlayerSheetPage.AUDIO -> VeloIcons.AudioTrack
                                                        PlayerSheetPage.SLEEP_TIMER -> VeloIcons.Timer
                                                        else -> VeloIcons.Settings
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(24.dp),
                                                        color = Color(0xFF25262B),
                                                        shadowElevation = 22.dp,
                                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable {
                                                                        activeSheetPage = if (activeSheetPage == PlayerSheetPage.SLEEP_TIMER) {
                                                                            PlayerSheetPage.MORE
                                                                        } else {
                                                                            PlayerSheetPage.MAIN
                                                                        }
                                                                    }
                                                                    .padding(horizontal = 13.dp, vertical = 10.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = subIcon,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(19.dp)
                                                                )
                                                                Text(
                                                                    text = subTitle,
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    color = Color.White,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                Icon(
                                                                    imageVector = VeloIcons.KeyboardArrowDown,
                                                                    contentDescription = "Collapse",
                                                                    tint = Color.White.copy(alpha = 0.72f),
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(max = 270.dp)
                                                                    .verticalScroll(rememberScrollState())
                                                                    .padding(vertical = 4.dp)
                                                            ) {
                                                                when (activeSheetPage) {
                                                                    PlayerSheetPage.QUALITY -> {
                                                                        ChatGptSubOptionRow(
                                                                            label = "Auto (Best)",
                                                                            accentColor = dynamicAccent, selected = state.selectedQualityId == null,
                                                                            onClick = {
                                                                                onSelectQuality(null)
                                                                                activeSheetPage = PlayerSheetPage.NONE
                                                                            }
                                                                        )
                                                                        playback?.videoQualities.orEmpty().forEach { q ->
                                                                            ChatGptSubOptionRow(
                                                                                label = "${q.label} · ${q.codecFamily}",
                                                                                accentColor = dynamicAccent, selected = state.selectedQualityId == q.id,
                                                                                onClick = {
                                                                                    onSelectQuality(q.id)
                                                                                    activeSheetPage = PlayerSheetPage.NONE
                                                                                }
                                                                            )
                                                                        }
                                                                    }
                                                                    PlayerSheetPage.SPEED -> {
                                                                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { sp ->
                                                                            ChatGptSubOptionRow(
                                                                                label = if (sp == 1.0f) "Normal (1x)" else "${sp}x",
                                                                                accentColor = dynamicAccent, selected = kotlin.math.abs(state.playbackSpeed - sp) < 0.01f,
                                                                                onClick = {
                                                                                    onSetPlaybackSpeed(sp)
                                                                                    activeSheetPage = PlayerSheetPage.NONE
                                                                                }
                                                                            )
                                                                        }
                                                                    }
                                                                    PlayerSheetPage.CAPTIONS -> {
                                                                        ChatGptSubOptionRow(
                                                                            label = "Off",
                                                                            accentColor = dynamicAccent, selected = !state.captionsEnabled || state.selectedCaptionId == null,
                                                                            onClick = {
                                                                                onSelectCaption(null)
                                                                                activeSheetPage = PlayerSheetPage.NONE
                                                                            }
                                                                        )
                                                                        val tracks = playback?.captions.orEmpty()
                                                                        if (tracks.isEmpty()) {
                                                                            Text(
                                                                                text = "No captions available for this video",
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                color = Color.White.copy(alpha = 0.6f),
                                                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                                                            )
                                                                        } else {
                                                                            tracks.forEach { cc ->
                                                                                ChatGptSubOptionRow(
                                                                                    label = cc.label,
                                                                                    accentColor = dynamicAccent, selected = state.captionsEnabled && state.selectedCaptionId == cc.id,
                                                                                    onClick = {
                                                                                        onSelectCaption(cc.id)
                                                                                        activeSheetPage = PlayerSheetPage.NONE
                                                                                    }
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                    PlayerSheetPage.AUDIO -> {
                                                                        playback?.audioTracks.orEmpty().forEach { au ->
                                                                            ChatGptSubOptionRow(
                                                                                label = au.label,
                                                                                accentColor = dynamicAccent, selected = state.selectedAudioTrackId == au.id,
                                                                                onClick = {
                                                                                    onSelectAudioTrack(au.id)
                                                                                    activeSheetPage = PlayerSheetPage.NONE
                                                                                }
                                                                            )
                                                                        }
                                                                    }
                                                                    PlayerSheetPage.MORE -> {
                                                                        ChatGptSubOptionRow(
                                                                            label = "Loop video",
                                                                            accentColor = dynamicAccent, selected = state.loopVideo,
                                                                            onClick = onToggleLoopVideo
                                                                        )
                                                                        ChatGptSubOptionRow(
                                                                            label = "Ambient mode",
                                                                            accentColor = dynamicAccent, selected = state.ambientMode,
                                                                            onClick = onToggleAmbientMode
                                                                        )
                                                                        ChatGptSubOptionRow(
                                                                            label = "Stable volume",
                                                                            accentColor = dynamicAccent, selected = state.stableVolume,
                                                                            onClick = onToggleStableVolume
                                                                        )
                                                                        ChatGptSubOptionRow(
                                                                            label = "Sleep timer (${state.sleepTimerMinutes?.let { "${it}m" } ?: "Off"})",
                                                                            accentColor = dynamicAccent, selected = state.sleepTimerMinutes != null,
                                                                            onClick = { activeSheetPage = PlayerSheetPage.SLEEP_TIMER }
                                                                        )
                                                                        ChatGptSubOptionRow(
                                                                            label = "Stats for nerds",
                                                                            accentColor = dynamicAccent, selected = state.statsForNerds,
                                                                            onClick = onToggleStatsForNerds
                                                                        )
                                                                    }
                                                                    PlayerSheetPage.SLEEP_TIMER -> {
                                                                        listOf<Int?>(null, 15, 30, 45, 60).forEach { mins ->
                                                                            ChatGptSubOptionRow(
                                                                                label = mins?.let { "$it minutes" } ?: "Off",
                                                                                selected = state.sleepTimerMinutes == mins, accentColor = dynamicAccent,
                                                                                onClick = {
                                                                                    onSetSleepTimer(mins)
                                                                                    activeSheetPage = PlayerSheetPage.NONE
                                                                                }
                                                                            )
                                                                        }
                                                                    }
                                                                    PlayerSheetPage.CHAPTERS -> {
                                                                        playback?.chapters.orEmpty().forEach { ch ->
                                                                            ChatGptSubOptionRow(
                                                                                label = ch.title,
                                                                                accentColor = dynamicAccent, selected = currentChapter?.startSeconds == ch.startSeconds,
                                                                                onClick = {
                                                                                    exoPlayer.seekTo(ch.startSeconds * 1000L)
                                                                                    activeSheetPage = PlayerSheetPage.NONE
                                                                                }
                                                                            )
                                                                        }
                                                                    }
                                                                    else -> Unit
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // CENTER: -10s | Large M3E Play/Pause | +10s
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(26.dp),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                IconButton(
                                    onClick = {
                                        val nextPos = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                        exoPlayer.seekTo(nextPos)
                                    },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = Color.Black.copy(alpha = 0.45f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.size(44.dp).tactilePress(0.84f)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.Replay10,
                                        contentDescription = "Rewind 10 seconds"
                                    )
                                }

                                val playCorner by animateDpAsState(
                                    targetValue = if (state.isPlaying) 18.dp else 32.dp,
                                    label = "playCorner"
                                )
                                Surface(
                                    onClick = onTogglePlayPause,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(playCorner),
                                    modifier = Modifier.size(62.dp).tactilePress(0.90f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (state.isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val nextPos = (exoPlayer.currentPosition + 10_000L).coerceAtMost(liveDurationMs)
                                        exoPlayer.seekTo(nextPos)
                                    },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = Color.Black.copy(alpha = 0.45f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.size(44.dp).tactilePress(0.84f)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.Forward10,
                                        contentDescription = "Forward 10 seconds"
                                    )
                                }
                            }

                            // BOTTOM: Timestamp pill + Chapter pill + Fit/Fill (fullscreen) + Fullscreen button + Scrubber
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "${formatTime(currentTimeSec)} / ${formatTime(totalDurationSec)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (currentChapter != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        if (state.isFullscreen) {
                                                            activeSheetPage = PlayerSheetPage.CHAPTERS
                                                        } else {
                                                            showCommentsSheet = false
                                                            showChaptersSheet = true
                                                        }
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = currentChapter.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Icon(
                                                    imageVector = VeloIcons.ChevronRight,
                                                    contentDescription = "Chapters",
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (state.isFullscreen) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { fillFullscreen = !fillFullscreen }
                                        ) {
                                            Text(
                                                text = if (fillFullscreen) "Fill" else "Fit",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetFullscreen(!state.isFullscreen)
                                        },
                                        modifier = Modifier.size(36.dp).tactilePress(0.84f)
                                    ) {
                                        Icon(
                                            imageVector = if (state.isFullscreen) VeloIcons.FullscreenExit else VeloIcons.Fullscreen,
                                            contentDescription = if (state.isFullscreen) "Exit fullscreen" else "Fullscreen",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                if (isScrubbing) {
                                    val scrubSec = (scrubFraction * totalDurationSec).toInt().coerceIn(0, totalDurationSec)
                                    val scrubChapter = playback?.chapters?.lastOrNull { it.startSeconds <= scrubSec }?.title
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        val previewWPx = with(density) { 148.dp.roundToPx() }
                                        val maxWidthPx = constraints.maxWidth
                                        val maxOffsetPx = (maxWidthPx - previewWPx).coerceAtLeast(0)
                                        StoryboardScrubPreview(
                                            storyboards = playback?.storyboards.orEmpty(),
                                            positionSec = scrubSec,
                                            chapterTitle = scrubChapter,
                                            modifier = Modifier.offset {
                                                val xPx = ((maxWidthPx * scrubFraction.coerceIn(0f, 1f)).toInt() - previewWPx / 2)
                                                    .coerceIn(0, maxOffsetPx)
                                                IntOffset(x = xPx, y = 0)
                                            }
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                ) {
                                    Slider(
                                        value = if (isScrubbing) scrubFraction.coerceIn(0f, 1f) else progress.coerceIn(0f, 1f),
                                        onValueChange = { fraction ->
                                            isScrubbing = true
                                            scrubFraction = fraction
                                            val scrubSec = (fraction * totalDurationSec).toInt()
                                            val chapters = playback?.chapters.orEmpty()
                                            if (chapters.isNotEmpty()) {
                                                val idx = chapters.indexOfLast { it.startSeconds <= scrubSec }
                                                if (idx != lastScrubChapterIdx && lastScrubChapterIdx != -1) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                lastScrubChapterIdx = idx
                                            }
                                            livePositionMs = (fraction * liveDurationMs).toLong()
                                        },
                                        onValueChangeFinished = {
                                            val seekMs = (scrubFraction * liveDurationMs).toLong()
                                            exoPlayer.seekTo(seekMs)
                                            onLiveProgress(video.id, scrubFraction)
                                            isScrubbing = false
                                            lastScrubChapterIdx = -1
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = dynamicAccent,
                                            activeTrackColor = dynamicAccent,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.34f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                    )

                                    val chaptersForBar = playback?.chapters.orEmpty()
                                    if ((sponsorSegments.isNotEmpty() || chaptersForBar.size > 1) && totalDurationSec > 0) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp)
                                                .height(5.dp)
                                        ) {
                                            val durF = totalDurationSec.toFloat().coerceAtLeast(1f)
                                            sponsorSegments.forEach { seg ->
                                                val startX = (seg.startSec / durF).coerceIn(0f, 1f) * size.width
                                                val endX = (seg.endSec / durF).coerceIn(0f, 1f) * size.width
                                                val segW = (endX - startX).coerceAtLeast(3f)
                                                drawRoundRect(
                                                    color = seg.barColor,
                                                    topLeft = Offset(startX, 0.5f),
                                                    size = Size(segW, size.height - 1f),
                                                    cornerRadius = CornerRadius(4f, 4f)
                                                )
                                            }
                                            chaptersForBar.drop(1).forEach { chapter ->
                                                val notchX = (chapter.startSeconds / durF).coerceIn(0.01f, 0.99f) * size.width
                                                drawRect(
                                                    color = Color(0xE60B0C0E),
                                                    topLeft = Offset(notchX - 1.5f, 0f),
                                                    size = Size(3f, size.height)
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

            // Unscaled 1.0x sibling PiP controls layer (crisp, native-size tap targets, zero 0.5x shrinkage!)
            if (isPipPhase && !isInSystemPip) {
                Box(
                    modifier = Modifier
                        .size(pipW, pipH)
                        .graphicsLayer {
                            val prog = if (isDraggingCollapse) liveCollapseProgress else collapseProgress.value
                            val activePipX = if (isDraggingPip) {
                                dragPosX
                            } else if (pipPosX.value.isNaN()) {
                                pipEndXPx
                            } else {
                                pipPosX.value
                            }
                            val activePipY = if (isDraggingPip) {
                                dragPosY
                            } else if (pipPosY.value.isNaN()) {
                                pipBottomYPx
                            } else {
                                pipPosY.value
                            }
                            translationX = activePipX * prog
                            translationY = expandedPlayerYPx + (activePipY - expandedPlayerYPx) * prog
                            alpha = ((prog - 0.55f) / 0.45f).coerceIn(0f, 1f)
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent, Color.Black.copy(alpha = 0.24f))
                                )
                            )
                    ) {
                        IconButton(
                            onClick = {
                                pipControlsVisible = true
                                onTogglePlayPause()
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.56f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) VeloIcons.Pause else VeloIcons.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                exoPlayer.pause()
                                exoPlayer.stop()
                                onDismiss()
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.56f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = VeloIcons.Close,
                                contentDescription = "Close mini player",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .background(Color(0xFFFF0033))
                        )
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet
    if (showCommentsSheet && state.isFullscreen) {
        val comments = state.commentsByVideoId[video.id].orEmpty()
        CommentsModalSheet(
            comments = comments,
            onDismiss = { showCommentsSheet = false },
            onAddComment = { text -> onAddComment(video.id, text) }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WatchMetadataContent(
    state: VeloTubeUiState,
    video: Video,
    channel: Channel,
    activeQualityLabel: String,
    dynamicAccent: Color,
    onOpenChannel: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleDislike: (String) -> Unit,
    onToggleWatchLater: (String) -> Unit,
    onOpenPlaylistMenu: (String) -> Unit,
    onShareVideo: (String) -> Unit,
    onCastClick: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiked = video.id in state.likedIds
    val isDisliked = video.id in state.dislikedIds
    val isSubscribed = channel.id in state.subscribedChannelIds
    val isWatchLater = video.id in state.watchLaterIds
    val comments = state.commentsByVideoId[video.id].orEmpty()
    val upNext = remember(state.visibleVideos, video.id) {
        state.visibleVideos.filterNot { it.id == video.id }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        // Title & metadata line (high-contrast onSurface!)
        item(key = "title_meta") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${video.viewsLabel} · ${video.ageLabel} · $activeQualityLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Channel row + Expressive Subscribe pill
        item(key = "channel_row") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(0.96f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenChannel(channel.id) }
                        .padding(vertical = 4.dp)
                ) {
                    ChannelAvatar(channel = channel, size = 42.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.subscriberCount,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isSubscribed) {
                    FilledTonalButton(
                        onClick = { onToggleSubscribe(channel.id) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.tactilePress(0.93f)
                    ) {
                        Text("Subscribed")
                    }
                } else {
                    Button(
                        onClick = { onToggleSubscribe(channel.id) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.tactilePress(0.93f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Subscribe")
                    }
                }
            }
        }

        // Expressive Action Bar: Joined Like/Dislike pill + Icon-only Watch Later, Save, Share
                item(key = "actions_row") {
            val activeRed = dynamicAccent
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .tactilePress(0.92f)
                                .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                .background(if (isLiked) activeRed.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable { onToggleLike(video.id) }
                                .padding(horizontal = 13.dp)
                        ) {
                            Icon(
                                imageVector = VeloIcons.ThumbUp,
                                contentDescription = "Like",
                                tint = if (isLiked) activeRed else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = formatCount(video.likesCount + if (isLiked) 1 else 0),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isLiked) activeRed else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .tactilePress(0.92f)
                                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                                .background(if (isDisliked) activeRed.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable { onToggleDislike(video.id) }
                                .padding(horizontal = 13.dp)
                        ) {
                            Icon(
                                imageVector = VeloIcons.ThumbDown,
                                contentDescription = "Dislike",
                                tint = if (isDisliked) activeRed else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            if (state.settings.returnYouTubeDislike) {
                                Text(
                                    text = formatCount(video.dislikesCount + if (isDisliked) 1 else 0),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isDisliked) activeRed else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onToggleWatchLater(video.id) },
                        modifier = Modifier.size(40.dp).tactilePress(0.90f),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isWatchLater) activeRed.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (isWatchLater) activeRed else MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = if (isWatchLater) VeloIcons.Bookmark else VeloIcons.BookmarkBorder,
                            contentDescription = "Watch later",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onOpenPlaylistMenu(video.id) },
                        modifier = Modifier.size(40.dp).tactilePress(0.90f),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = VeloIcons.PlaylistAdd,
                            contentDescription = "Save to playlist",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onCastClick,
                        modifier = Modifier.size(40.dp).tactilePress(0.90f),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = VeloIcons.Cast,
                            contentDescription = "Cast",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onShareVideo(video.id) },
                        modifier = Modifier.size(40.dp).tactilePress(0.90f),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = VeloIcons.Share,
                            contentDescription = "Share",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Expressive Comments Preview Card
        item(key = "comments_preview") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenComments)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Comments · ${comments.size}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val preview = comments.firstOrNull()
                    Text(
                        text = if (preview != null) "${preview.author}: ${preview.text}" else "Tap to add a comment...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Up Next section header
        item(key = "up_next_header") {
            Text(
                text = "Up next",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(items = upNext, key = { "upnext_${it.id}" }, contentType = { "upnext_row" }) { nextVideo ->
            val nextChannel = state.channelFor(nextVideo.channelId)
            val rowHaptics = LocalHapticFeedback.current
            @OptIn(ExperimentalFoundationApi::class)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = { onOpenVideo(nextVideo.id) },
                        onLongClick = {
                            rowHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenPlaylistMenu(nextVideo.id)
                        }
                    )
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(146.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                ) {
                    VideoThumbnailArtwork(video = nextVideo, modifier = Modifier.fillMaxSize())
                    if (nextVideo.durationSec > 0) {
                        Surface(
                            color = Color(0xD909090B),
                            shape = RoundedCornerShape(5.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = nextVideo.durationFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = nextVideo.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${nextChannel.name} · ${nextVideo.viewsLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ============================================================================================
// Two-Level Material 3 Expressive Player Settings Sheets (matching YouTube 1000132221/1000132222)
// ============================================================================================

@Composable
private fun PlayerSettingsMainSheet(
    qualityValue: String,
    speedValue: String,
    captionsValue: String,
    audioValue: String,
    hasPremiumStream: Boolean,
    onQuality: () -> Unit,
    onSpeed: () -> Unit,
    onCaptions: () -> Unit,
    onAudio: () -> Unit,
    onLockScreen: () -> Unit,
    onMore: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        PlayerSettingActionRow(
            icon = VeloIcons.Tune,
            title = "Quality",
            trailingValue = qualityValue,
            badgeText = if (hasPremiumStream) "Premium" else null,
            onClick = onQuality
        )
        PlayerSettingActionRow(
            icon = VeloIcons.Speed,
            title = "Playback speed",
            trailingValue = speedValue,
            onClick = onSpeed
        )
        PlayerSettingActionRow(
            icon = VeloIcons.ClosedCaptionOff,
            title = "Captions",
            trailingValue = captionsValue,
            onClick = onCaptions
        )
        PlayerSettingActionRow(
            icon = VeloIcons.AudioTrack,
            title = "Audio track",
            trailingValue = audioValue,
            onClick = onAudio
        )
        PlayerSettingActionRow(
            icon = VeloIcons.Lock,
            title = "Lock screen",
            trailingValue = null,
            showChevron = false,
            onClick = onLockScreen
        )
        PlayerSettingActionRow(
            icon = VeloIcons.Settings,
            title = "More",
            trailingValue = null,
            onClick = onMore
        )
    }
}

@Composable
private fun PlayerSettingsMoreSheet(
    loopVideo: Boolean,
    ambientMode: Boolean,
    stableVolume: Boolean,
    sleepTimerMinutes: Int?,
    statsForNerds: Boolean,
    onBack: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleAmbient: () -> Unit,
    onToggleStableVolume: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleStats: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        SheetHeader(title = "More settings", onBack = onBack)

        PlayerSettingToggleRow(
            icon = VeloIcons.Loop,
            title = "Loop video",
            checked = loopVideo,
            onCheckedChange = { onToggleLoop() }
        )
        PlayerSettingToggleRow(
            icon = VeloIcons.Ambient,
            title = "Ambient mode",
            checked = ambientMode,
            onCheckedChange = { onToggleAmbient() }
        )
        PlayerSettingToggleRow(
            icon = VeloIcons.Equalizer,
            title = "Stable volume",
            checked = stableVolume,
            onCheckedChange = { onToggleStableVolume() }
        )
        PlayerSettingActionRow(
            icon = VeloIcons.Timer,
            title = "Sleep timer",
            trailingValue = sleepTimerMinutes?.let { "${it}m" } ?: "Off",
            onClick = onOpenSleepTimer
        )
        PlayerSettingToggleRow(
            icon = VeloIcons.Tune,
            title = "Stats for nerds",
            checked = statsForNerds,
            onCheckedChange = { onToggleStats() }
        )
    }
}

@Composable
private fun QualityPickerSheet(
    playback: ExtractedPlayback?,
    selectedQualityId: String?,
    isPremiumSignedIn: Boolean,
    onBack: () -> Unit,
    onSelect: (String?) -> Unit,
    onOpenPremiumSignIn: () -> Unit
) {
    val qualities = playback?.videoQualities.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        SheetHeader(title = "Quality", onBack = onBack)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            item(key = "q_auto") {
                SelectionRow(
                    title = "Auto (Recommended)",
                    subtitle = if (playback?.hlsUrl != null) "Adaptive HLS stream" else "Best available",
                    selected = selectedQualityId == null,
                    onClick = { onSelect(null) }
                )
            }
            items(items = qualities, key = { it.id }, contentType = { "quality_row" }) { q ->
                val sub = buildString {
                    if (q.isPremiumEnhanced) append("Enhanced bitrate · ")
                    if (q.codec.isNotBlank()) append(q.codec)
                    if (q.bitrate > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${q.bitrate / 1000} kbps")
                    }
                }.ifBlank { null }
                SelectionRow(
                    title = q.label,
                    subtitle = sub,
                    badge = when {
                        q.isHdr -> "HDR"
                        q.isPremiumEnhanced -> "Premium"
                        q.codecFamily == "AV1" -> "AV1"
                        q.codecFamily == "VP9" -> "VP9"
                        else -> null
                    },
                    selected = selectedQualityId == q.id,
                    onClick = { onSelect(q.id) }
                )
            }
        }

        if (!isPremiumSignedIn) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "1080p Premium",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenPremiumSignIn) {
                        Text("Sign in")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSpeedSheet(
    currentSpeed: Float,
    onBack: () -> Unit,
    onSelect: (Float) -> Unit
) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 16.dp)
    ) {
        SheetHeader(title = "Playback speed", onBack = onBack)

        Text(
            text = "${"%.2f".format(currentSpeed).trimEnd('0').trimEnd('.')}x",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Slider(
            value = currentSpeed,
            onValueChange = { raw ->
                val snapped = (raw * 20f).roundToInt() / 20f
                onSelect(snapped)
            },
            valueRange = 0.25f..3.0f,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = presets, key = { it }, contentType = { "speed_preset" }) { speed ->
                val active = kotlin.math.abs(currentSpeed - speed) < 0.02f
                Surface(
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(speed) }
                ) {
                    Text(
                        text = if (speed == 1.0f) "Normal" else "${speed}x",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptionsPickerSheet(
    playback: ExtractedPlayback?,
    selectedCaptionId: String?,
    onBack: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val captions = playback?.captions.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        SheetHeader(title = "Captions", onBack = onBack)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            item(key = "cc_off") {
                SelectionRow(
                    title = "Off",
                    selected = selectedCaptionId == null,
                    onClick = { onSelect(null) }
                )
            }
            items(items = captions, key = { it.id }, contentType = { "caption_row" }) { cap ->
                SelectionRow(
                    title = cap.label,
                    subtitle = if (cap.isAutoGenerated) "Auto-generated" else null,
                    selected = selectedCaptionId == cap.id,
                    onClick = { onSelect(cap.id) }
                )
            }
        }
    }
}

@Composable
private fun AudioTrackPickerSheet(
    playback: ExtractedPlayback?,
    selectedAudioId: String?,
    onBack: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val tracks = playback?.audioTracks.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        SheetHeader(title = "Audio track", onBack = onBack)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            items(items = tracks, key = { it.id }, contentType = { "audio_track_row" }) { track ->
                SelectionRow(
                    title = track.label,
                    subtitle = "${track.codec} · ${track.bitrate} kbps",
                    selected = selectedAudioId == track.id,
                    onClick = { onSelect(track.id) }
                )
            }
        }
    }
}

@Composable
private fun SleepTimerSheet(
    selectedMinutes: Int?,
    onBack: () -> Unit,
    onSelect: (Int?) -> Unit
) {
    val options = listOf<Int?>(null, 10, 15, 30, 45, 60)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        SheetHeader(title = "Sleep timer", onBack = onBack)
        options.forEach { mins ->
            SelectionRow(
                title = mins?.let { "$it minutes" } ?: "Off",
                selected = selectedMinutes == mins,
                onClick = { onSelect(mins) }
            )
        }
    }
}

@Composable
private fun ChaptersSheet(
    playback: ExtractedPlayback?,
    currentTimeSec: Int,
    onSelectChapter: (Int) -> Unit
) {
    val chapters = playback?.chapters.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 12.dp)
    ) {
        Text(
            text = "Chapters",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
        val activeChapter = remember(chapters, currentTimeSec) {
            chapters.lastOrNull { it.startSeconds <= currentTimeSec }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            items(items = chapters, key = { "${it.startSeconds}_${it.title}" }, contentType = { "chapter_row" }) { ch ->
                val isCurrent = activeChapter == ch
                SelectionRow(
                    title = ch.title,
                    subtitle = formatTime(ch.startSeconds),
                    selected = isCurrent,
                    onClick = { onSelectChapter(ch.startSeconds) }
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(imageVector = VeloIcons.ArrowBack, contentDescription = "Back")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun PlayerSettingActionRow(
    icon: ImageVector,
    title: String,
    trailingValue: String?,
    badgeText: String? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(0.98f)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        if (badgeText != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        if (trailingValue != null) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                imageVector = VeloIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PlayerSettingToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(0.98f)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
private fun SelectionRow(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(0.98f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(1.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = Color.White
                )
                if (badge != null) {
                    Surface(
                        color = if (badge == "HDR") Color(0xFFF59E0B) else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badge == "HDR") Color.Black else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = VeloIcons.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsModalSheet(
    comments: List<VideoComment>,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "Comments (${comments.size})",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft)
                            draft = ""
                        }
                    }
                ) {
                    Text("Post")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                items(items = comments, key = { it.id }, contentType = { "comment_row" }) { comment ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "${comment.author} · ${comment.age}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = comment.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatGptMenuRow(
    icon: ImageVector,
    label: String,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.width(10.dp))
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = VeloIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.58f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ChatGptSubOptionRow(
    label: String,
    selected: Boolean,
    accentColor: Color = Color(0xFFFF3B30),
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) accentColor else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = VeloIcons.Check,
                contentDescription = "Selected",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}


@Composable
private fun DockedCommentsPanel(
    comments: List<VideoComment>,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var sortNewest by remember { mutableStateOf(false) }
    val sortedComments = remember(comments, sortNewest) {
        if (sortNewest) comments.reversed() else comments
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)
            ) {
                Text(
                    text = "Comments",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = comments.size.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = VeloIcons.Close,
                        contentDescription = "Close comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                listOf(false to "Top", true to "Newest").forEach { (isNewest, label) ->
                    val selected = sortNewest == isNewest
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { sortNewest = isNewest }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 8.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (sortedComments.isEmpty()) {
                    item(key = "no_comments") {
                        Text(
                            text = "No comments yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(items = sortedComments, key = { it.id }, contentType = { "docked_comment" }) { comment ->
                        val initial = comment.author.removePrefix("@").firstOrNull()?.uppercase() ?: "U"
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${comment.author} · ${comment.age}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = VeloIcons.ThumbUp,
                                        contentDescription = "Like comment",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Icon(
                                        imageVector = VeloIcons.ThumbDown,
                                        contentDescription = "Dislike comment",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Add a comment...", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft)
                            draft = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Post")
                }
            }
        }
    }
}

@Composable
private fun DockedChaptersPanel(
    video: Video,
    playback: ExtractedPlayback?,
    currentTimeSec: Int,
    onDismiss: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val chapters = playback?.chapters.orEmpty()
    val activeChapter = remember(chapters, currentTimeSec) {
        chapters.lastOrNull { it.startSeconds <= currentTimeSec }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)
            ) {
                Text(
                    text = "Chapters",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = VeloIcons.Close,
                        contentDescription = "Close chapters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (chapters.isEmpty()) {
                    item(key = "no_chapters") {
                        Text(
                            text = "No chapters available.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(
                        items = chapters,
                        key = { "${it.startSeconds}_${it.title}" },
                        contentType = { "docked_chapter" }
                    ) { ch ->
                        val isCurrent = activeChapter == ch
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.surfaceContainerLow
                                    else Color.Transparent
                                )
                                .clickable { onSelectChapter(ch.startSeconds) }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(104.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(
                                        1.dp,
                                        if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                            ) {
                                VideoThumbnailArtwork(video = video, modifier = Modifier.fillMaxSize())
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = formatTime(ch.startSeconds),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF60A5FA),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
