package com.velotube.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.velotube.model.VeloTubeRoute
import com.velotube.model.VeloTubeUiState
import com.velotube.state.VeloTubeViewModel
import com.velotube.ui.components.LayeredVideoContextMenu
import com.velotube.ui.components.VeloTubeBottomNavBar
import com.velotube.ui.components.VeloTubeTopBar
import com.velotube.ui.screens.ChannelScreen
import com.velotube.ui.screens.HomeScreen
import com.velotube.ui.screens.LibraryScreen
import com.velotube.ui.screens.PersistentYouTubePlayerOverlay
import com.velotube.ui.screens.SearchScreen
import com.velotube.ui.screens.SettingsScreen
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VeloTubeApp(
    isInSystemPip: Boolean = false,
    viewModel: VeloTubeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current

    val backProgress = remember { Animatable(0f) }
    var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    PredictiveBackHandler(
        enabled = state.backStack.size > 1 ||
            state.isFullscreen ||
            state.isPlayerExpanded ||
            state.contextMenuVideoId != null
    ) { progressFlow ->
        try {
            progressFlow.collect { event ->
                backSwipeEdge = event.swipeEdge
                backProgress.snapTo(event.progress)
            }
            backProgress.snapTo(0f)
            viewModel.navigateBack()
        } catch (_: CancellationException) {
            backProgress.animateTo(0f, animationSpec = spatialSpring)
        }
    }

    val previousRoute = state.previousRoute
    val showUnderlay by remember(previousRoute, state.isFullscreen, state.isPlayerExpanded, state.contextMenuVideoId) {
        derivedStateOf {
            backProgress.value > 0.001f &&
                previousRoute != null &&
                !state.isFullscreen &&
                !state.isPlayerExpanded &&
                state.contextMenuVideoId == null
        }
    }
    val maxShiftPx = remember(density) { with(density) { 42.dp.toPx() } }
    val swipeCornerShape = remember { RoundedCornerShape(28.dp) }

    val onCopyLink: (String) -> Unit = { videoId ->
        clipboardManager.setText(AnnotatedString("https://youtu.be/$videoId"))
        viewModel.notifyLinkCopied()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showUnderlay && previousRoute != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress.value.coerceIn(0f, 1f)
                        val s = 0.94f + (0.06f * p)
                        scaleX = s
                        scaleY = s
                        alpha = 0.72f + (0.28f * p)
                    }
            ) {
                RouteScaffold(
                    route = previousRoute,
                    state = state,
                    viewModel = viewModel
                )
            }
        }

        val foregroundModifier = if (showUnderlay) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = backProgress.value.coerceIn(0f, 1f)
                    val s = 1f - (0.11f * p)
                    val shiftSign = if (backSwipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
                    scaleX = s
                    scaleY = s
                    translationX = shiftSign * maxShiftPx * p
                    shape = swipeCornerShape
                    clip = true
                }
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = foregroundModifier) {
            RouteScaffold(
                route = state.currentRoute,
                state = state,
                viewModel = viewModel
            )
        }

        // Single persistent 1:1 morphing YouTube Player Overlay (Expanded Watch <-> Fullscreen <-> Floating 16:9 PiP)
        if (state.activeVideo != null && state.currentRoute !is VeloTubeRoute.Settings) {
            PersistentYouTubePlayerOverlay(
                state = state,
                isInSystemPip = isInSystemPip,
                progressFlow = viewModel.playbackProgress,
                onMinimize = viewModel::minimizePlayer,
                onExpand = viewModel::expandPlayer,
                onDismiss = viewModel::dismissMiniPlayer,
                onToggleCaptions = viewModel::toggleCaptions,
                onCastClick = viewModel::notifyCastPrompt,
                onTogglePlayPause = viewModel::togglePlayPause,
                onLiveProgress = viewModel::updateLiveProgress,
                onRetryStream = viewModel::retryActiveStream,
                onSetFullscreen = viewModel::setFullscreen,
                onOpenChannel = viewModel::openChannel,
                onToggleSubscribe = viewModel::toggleSubscribe,
                onToggleLike = viewModel::toggleLike,
                onToggleDislike = viewModel::toggleDislike,
                onToggleWatchLater = viewModel::toggleWatchLater,
                onOpenPlaylistMenu = viewModel::openContextMenu,
                onShareVideo = onCopyLink,
                onAddComment = viewModel::addComment,
                onOpenVideo = viewModel::openVideo,
                onPlayNext = viewModel::playNextVideo,
                onSelectQuality = viewModel::selectQuality,
                onSelectAudioTrack = viewModel::selectAudioTrack,
                onSelectCaption = viewModel::selectCaption,
                onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                onToggleAutoplay = viewModel::toggleAutoplay,
                onToggleLoopVideo = viewModel::toggleLoopVideo,
                onToggleAmbientMode = viewModel::toggleAmbientMode,
                onToggleStableVolume = viewModel::toggleStableVolume,
                onSetSleepTimer = viewModel::setSleepTimer,
                onToggleStatsForNerds = viewModel::toggleStatsForNerds,
                onOpenAppSettings = { viewModel.navigateTo(VeloTubeRoute.Settings) },
                modifier = Modifier.fillMaxSize()
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 88.dp)
        )

        val menuVideo = state.contextMenuVideoId?.let { id ->
            state.videos.firstOrNull { it.id == id }
                ?: state.remoteSearchResults.firstOrNull { it.id == id }
        }
        LayeredVideoContextMenu(
            video = menuVideo,
            isInWatchLater = menuVideo?.id in state.watchLaterIds,
            playlists = state.playlists,
            onDismiss = viewModel::closeContextMenu,
            onToggleWatchLater = {
                menuVideo?.let { viewModel.toggleWatchLater(it.id) }
            },
            onTogglePlaylist = { playlistId ->
                menuVideo?.let { viewModel.toggleVideoInPlaylist(playlistId, it.id) }
            },
            showGoToChannel = state.currentRoute !is VeloTubeRoute.ChannelDetail,
            onGoToChannel = {
                menuVideo?.let { viewModel.openChannel(it.channelId) }
            },
            onCopyLink = {
                menuVideo?.let { onCopyLink(it.id) }
            },
            onNotInterested = {
                menuVideo?.let { viewModel.hideVideo(it.id) }
            }
        )
    }
}

@Composable
private fun RouteScaffold(
    route: VeloTubeRoute,
    state: VeloTubeUiState,
    viewModel: VeloTubeViewModel
) {
    val channelTitle = (route as? VeloTubeRoute.ChannelDetail)?.let {
        state.channelFor(it.channelId).name
    }
    val showBottomBar = route !is VeloTubeRoute.Settings
    var dockVisible by remember(route) { mutableStateOf(true) }
    val dockScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f && dockVisible) {
                    dockVisible = false
                } else if (available.y > 8f && !dockVisible) {
                    dockVisible = true
                }
                return Offset.Zero
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!state.isFullscreen && route !is VeloTubeRoute.Home && route !is VeloTubeRoute.Watch) {
                VeloTubeTopBar(
                    route = route,
                    isSyncing = state.isSyncing,
                    lastSyncedLabel = state.lastSyncedLabel,
                    searchQuery = state.searchQuery,
                    captionsEnabled = state.captionsEnabled,
                    channelTitle = channelTitle,
                    onBack = { viewModel.navigateBack() },
                    onSyncClick = viewModel::triggerSync,
                    onOpenLibrary = { viewModel.selectTopLevelTab(VeloTubeRoute.Library) },
                    onOpenSettings = { viewModel.navigateTo(VeloTubeRoute.Settings) },
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onToggleCaptions = viewModel::toggleCaptions,
                    onCastClick = viewModel::notifyCastPrompt
                )
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .nestedScroll(dockScrollConnection)
            .padding(top = innerPadding.calculateTopPadding())

        val spatialIntSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val fastFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

        AnimatedContent(
            targetState = route,
            transitionSpec = {
                when {
                    targetState is VeloTubeRoute.ChannelDetail || targetState is VeloTubeRoute.Settings -> {
                        (slideInHorizontally(spatialIntSpec) { it / 4 } + fadeIn(effectsSpec)) togetherWith
                            (slideOutHorizontally(spatialIntSpec) { -it / 8 } + fadeOut(effectsSpec))
                    }
                    initialState is VeloTubeRoute.ChannelDetail || initialState is VeloTubeRoute.Settings -> {
                        (slideInHorizontally(spatialIntSpec) { -it / 8 } + fadeIn(effectsSpec)) togetherWith
                            (slideOutHorizontally(spatialIntSpec) { it / 4 } + fadeOut(effectsSpec))
                    }
                    else -> {
                        (fadeIn(effectsSpec) + scaleIn(initialScale = 0.98f, animationSpec = fastFloatSpec)) togetherWith
                            fadeOut(effectsSpec)
                    }
                }
            },
            label = "routeTransition"
        ) { targetRoute ->
            when (targetRoute) {
                is VeloTubeRoute.Home, is VeloTubeRoute.Watch -> {
                    HomeScreen(
                        state = state,
                        bottomPadding = innerPadding,
                        onSelectFilter = viewModel::setFeedFilter,
                        onRefresh = viewModel::triggerSync,
                        onOpenVideo = viewModel::openVideo,
                        onOpenChannel = viewModel::openChannel,
                        onOpenVideoMenu = viewModel::openContextMenu,
                        onCastClick = viewModel::notifyCastPrompt,
                        onOpenSettings = { viewModel.navigateTo(VeloTubeRoute.Settings) },
                        onOpenSearch = { viewModel.selectTopLevelTab(VeloTubeRoute.Search) },
                        modifier = contentModifier
                    )
                }
                is VeloTubeRoute.Library -> {
                    LibraryScreen(
                        state = state,
                        bottomPadding = innerPadding,
                        onSyncNow = viewModel::triggerSync,
                        onOpenChannel = viewModel::openChannel,
                        onOpenVideo = viewModel::openVideo,
                        modifier = contentModifier
                    )
                }
                is VeloTubeRoute.Search -> {
                    SearchScreen(
                        state = state,
                        bottomPadding = innerPadding,
                        onSelectScope = viewModel::setSearchScope,
                        onOpenVideo = viewModel::openVideo,
                        onOpenVideoMenu = viewModel::openContextMenu,
                        modifier = contentModifier
                    )
                }
                is VeloTubeRoute.ChannelDetail -> {
                    ChannelScreen(
                        channelId = targetRoute.channelId,
                        state = state,
                        bottomPadding = innerPadding,
                        onToggleSubscribe = viewModel::toggleSubscribe,
                        onOpenVideo = viewModel::openVideo,
                        onOpenVideoMenu = viewModel::openContextMenu,
                        modifier = contentModifier
                    )
                }
                is VeloTubeRoute.Settings -> {
                    SettingsScreen(
                        settings = state.settings,
                        isYouTubePremiumSignedIn = state.isYouTubePremiumSignedIn,
                        bottomPadding = innerPadding,
                        onUpdateSettings = viewModel::updateSettings,
                        onSetPremiumCookies = viewModel::setYouTubePremiumCookies,
                        modifier = contentModifier
                    )
                }
            }
        }
    }
    if (showBottomBar && !state.isFullscreen) {
        VeloTubeBottomNavBar(
            currentRoute = route,
            visible = dockVisible && !state.isPlayerExpanded,
            onSelectTab = viewModel::selectTopLevelTab,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
    }
}
