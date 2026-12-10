package com.velotube.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.velotube.model.VeloTubeRoute
import com.velotube.model.VeloTubeUiState
import com.velotube.state.VeloTubeViewModel
import com.velotube.ui.components.FloatingMiniPlayer
import com.velotube.ui.components.LayeredVideoContextMenu
import com.velotube.ui.components.VeloTubeTopBar
import com.velotube.ui.screens.ChannelScreen
import com.velotube.ui.screens.HomeScreen
import com.velotube.ui.screens.LibraryScreen
import com.velotube.ui.screens.SearchScreen
import com.velotube.ui.screens.SettingsScreen
import com.velotube.ui.screens.WatchScreen
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VeloTubeApp(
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

    PredictiveBackHandler(enabled = state.backStack.size > 1 || state.isFullscreen || state.contextMenuVideoId != null) { progressFlow ->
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

    val progress = backProgress.value.coerceIn(0f, 1f)
    val previousRoute = state.previousRoute
    val showUnderlay = progress > 0.001f && previousRoute != null && !state.isFullscreen && state.contextMenuVideoId == null

    val fabBottomLift by animateDpAsState(
        targetValue = if (state.showMiniPlayer) 80.dp else 16.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "searchFabLift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showUnderlay && previousRoute != null) {
            val underlayScale = 0.94f + (0.06f * progress)
            val underlayAlpha = 0.72f + (0.28f * progress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = underlayScale
                        scaleY = underlayScale
                        alpha = underlayAlpha
                    }
            ) {
                RouteScaffold(
                    route = previousRoute,
                    state = state,
                    viewModel = viewModel
                )
            }
        }

        val foregroundScale = 1f - (0.11f * progress)
        val foregroundCorner = (28f * progress).dp
        val maxShiftPx = with(density) { 42.dp.toPx() }
        val shiftSign = if (backSwipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        val foregroundTranslationX = shiftSign * maxShiftPx * progress

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = foregroundScale
                    scaleY = foregroundScale
                    translationX = foregroundTranslationX
                }
                .clip(RoundedCornerShape(foregroundCorner))
        ) {
            RouteScaffold(
                route = state.currentRoute,
                state = state,
                viewModel = viewModel
            )
        }

        MediumFloatingActionButton(
            onClick = { viewModel.navigateTo(VeloTubeRoute.Search) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = fabBottomLift)
                .animateFloatingActionButton(
                    visible = state.showSearchFab && !state.isFullscreen,
                    alignment = Alignment.BottomEnd
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search YouTube and library",
                modifier = Modifier.size(28.dp)
            )
        }

        FloatingMiniPlayer(
            visible = state.showMiniPlayer,
            video = state.activeVideo,
            channel = state.activeVideo?.let { state.channelFor(it.channelId) },
            isPlaying = state.isPlaying,
            onOpenWatch = {
                state.activeVideoId?.let { viewModel.openVideo(it) }
            },
            onTogglePlayPause = viewModel::togglePlayPause,
            onDismiss = viewModel::dismissMiniPlayer,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (state.showMiniPlayer) 82.dp else 16.dp)
        )

        val menuVideo = state.contextMenuVideoId?.let { id ->
            state.videos.firstOrNull { it.id == id }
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
            onGoToChannel = {
                menuVideo?.let { viewModel.navigateTo(VeloTubeRoute.ChannelDetail(it.channelId)) }
            },
            onCopyLink = {
                menuVideo?.let {
                    clipboardManager.setText(AnnotatedString("https://youtu.be/${it.id}"))
                    viewModel.notifyLinkCopied()
                }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!state.isFullscreen) {
                VeloTubeTopBar(
                    route = route,
                    isSyncing = state.isSyncing,
                    lastSyncedLabel = state.lastSyncedLabel,
                    searchQuery = state.searchQuery,
                    captionsEnabled = state.captionsEnabled,
                    channelTitle = channelTitle,
                    onBack = { viewModel.navigateBack() },
                    onSyncClick = viewModel::triggerSync,
                    onOpenLibrary = { viewModel.navigateTo(VeloTubeRoute.Library) },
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
            .padding(top = innerPadding.calculateTopPadding())

        when (route) {
            is VeloTubeRoute.Home -> {
                HomeScreen(
                    state = state,
                    bottomPadding = innerPadding,
                    onSelectFilter = viewModel::setFeedFilter,
                    onOpenVideo = viewModel::openVideo,
                    onOpenChannel = { viewModel.navigateTo(VeloTubeRoute.ChannelDetail(it)) },
                    onOpenVideoMenu = viewModel::openContextMenu,
                    modifier = contentModifier
                )
            }
            is VeloTubeRoute.Library -> {
                LibraryScreen(
                    state = state,
                    bottomPadding = innerPadding,
                    onSyncNow = viewModel::triggerSync,
                    onOpenChannel = { viewModel.navigateTo(VeloTubeRoute.ChannelDetail(it)) },
                    onOpenVideo = viewModel::openVideo,
                    modifier = contentModifier
                )
            }
            is VeloTubeRoute.Search -> {
                SearchScreen(
                    state = state,
                    bottomPadding = innerPadding,
                    onOpenVideo = viewModel::openVideo,
                    onOpenVideoMenu = viewModel::openContextMenu,
                    modifier = contentModifier
                )
            }
            is VeloTubeRoute.Watch -> {
                WatchScreen(
                    videoId = route.videoId,
                    state = state,
                    bottomPadding = innerPadding,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekBySeconds = viewModel::seekBySeconds,
                    onSeekToFraction = viewModel::seekToFraction,
                    onSetFullscreen = viewModel::setFullscreen,
                    onOpenChannel = { viewModel.navigateTo(VeloTubeRoute.ChannelDetail(it)) },
                    onToggleSubscribe = viewModel::toggleSubscribe,
                    onToggleLike = viewModel::toggleLike,
                    onToggleWatchLater = viewModel::toggleWatchLater,
                    onOpenPlaylistMenu = viewModel::openContextMenu,
                    onAddComment = viewModel::addComment,
                    onOpenVideo = viewModel::openVideo,
                    modifier = contentModifier
                )
            }
            is VeloTubeRoute.ChannelDetail -> {
                ChannelScreen(
                    channelId = route.channelId,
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
                    bottomPadding = innerPadding,
                    onUpdateSettings = viewModel::updateSettings,
                    modifier = contentModifier
                )
            }
        }
    }
}
