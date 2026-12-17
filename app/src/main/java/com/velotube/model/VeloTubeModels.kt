package com.velotube.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.velotube.data.ExtractedPlayback

@Immutable
data class Channel(
    val id: String,
    val name: String,
    val handle: String,
    val initials: String,
    val subscriberCount: String,
    val accentColor: Color,
    val avatarUrl: String? = null
)

@Immutable
data class SponsorSegment(
    val startFraction: Float,
    val endFraction: Float,
    val label: String = "Sponsor"
)

@Immutable
data class VideoComment(
    val id: String,
    val author: String,
    val age: String,
    val text: String
)

@Immutable
data class Video(
    val id: String,
    val channelId: String,
    val title: String,
    val durationSec: Int,
    val initialProgress: Float,
    val viewsLabel: String,
    val ageLabel: String,
    val isToday: Boolean,
    val is4kHdr: Boolean,
    val isLongForm: Boolean,
    val tag: String,
    val qualityBadge: String,
    val likesCount: Int,
    val dislikesCount: Int,
    val captionLine: String,
    val artworkGradient: List<Color>,
    val ambientGlow: Color,
    val sponsorSegment: SponsorSegment? = null,
    val thumbnailUrl: String? = null,
    val isRealYouTube: Boolean = false
) {
    val durationFormatted: String
        get() = formatTime(durationSec)

    fun remainingMinutes(progress: Float): Int {
        val remainingSec = ((1f - progress.coerceIn(0f, 1f)) * durationSec).toInt()
        return (remainingSec / 60).coerceAtLeast(1)
    }
}

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val videoIds: List<String>
)

enum class FeedFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UNWATCHED("Unwatched"),
    FOUR_K_HDR("4K HDR"),
    LONG_FORM("Long-form")
}

enum class SearchScope(val label: String) {
    ALL("All"),
    YOUTUBE("YouTube"),
    LIBRARY("Library")
}

sealed interface VeloTubeRoute {
    data object Home : VeloTubeRoute
    data object Library : VeloTubeRoute
    data object Search : VeloTubeRoute
    data class Watch(val videoId: String) : VeloTubeRoute
    data class ChannelDetail(val channelId: String) : VeloTubeRoute
    data object Settings : VeloTubeRoute
}

enum class VideoCodecPreference(val label: String) {
    AUTO("Auto"),
    AV1("AV1"),
    VP9("VP9"),
    H264("H.264")
}

@Immutable
data class VeloTubeSettings(
    val liveSubscriptionSync: Boolean = true,
    val watchHistorySync: Boolean = true,
    val sponsorBlockAutoSkip: Boolean = true,
    val returnYouTubeDislike: Boolean = true,
    val pausableComposition120Hz: Boolean = true,
    val http3CronetPrewarm: Boolean = true,
    val matchDisplayRefreshRate: Boolean = true,
    val deArrowEnabled: Boolean = false,
    val preferredVideoCodec: VideoCodecPreference = VideoCodecPreference.AUTO
)

@Immutable
data class VeloTubeUiState(
    val backStack: List<VeloTubeRoute> = listOf(VeloTubeRoute.Home),
    val channels: List<Channel> = SampleData.channels,
    val videos: List<Video> = SampleData.videos,
    val hiddenVideoIds: Set<String> = emptySet(),
    val progressByVideoId: Map<String, Float> = SampleData.videos.associate { it.id to it.initialProgress },
    val watchLaterIds: List<String> = listOf("v2", "v4"),
    val likedIds: Set<String> = setOf("v1"),
    val dislikedIds: Set<String> = emptySet(),
    val subscribedChannelIds: Set<String> = SampleData.channels.map { it.id }.toSet(),
    val playlists: List<Playlist> = SampleData.playlists,
    val commentsByVideoId: Map<String, List<VideoComment>> = SampleData.comments,
    val activeFilter: FeedFilter = FeedFilter.ALL,
    val searchQuery: String = "",
    val searchScope: SearchScope = SearchScope.ALL,
    val remoteSearchResults: List<Video> = emptyList(),
    val isSearchingRemote: Boolean = false,
    val activeVideoId: String? = null,
    val isPlayerExpanded: Boolean = false,
    val extractedPlayback: ExtractedPlayback? = null,
    val selectedQualityId: String? = null,
    val selectedAudioTrackId: String? = null,
    val selectedCaptionId: String? = null,
    val playbackSpeed: Float = 1.0f,
    val autoplayEnabled: Boolean = true,
    val loopVideo: Boolean = false,
    val ambientMode: Boolean = true,
    val stableVolume: Boolean = true,
    val sleepTimerMinutes: Int? = null,
    val statsForNerds: Boolean = false,
    val isYouTubePremiumSignedIn: Boolean = false,
    val isLoadingStream: Boolean = false,
    val streamError: String? = null,
    val isPlaying: Boolean = false,
    val captionsEnabled: Boolean = false,
    val isFullscreen: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedLabel: String = "Synced",
    val settings: VeloTubeSettings = VeloTubeSettings(),
    val queueVideoIds: List<String> = emptyList(),
    val contextMenuVideoId: String? = null
) {
    val currentRoute: VeloTubeRoute
        get() = backStack.last()

    val previousRoute: VeloTubeRoute?
        get() = backStack.dropLast(1).lastOrNull()

    val visibleVideos: List<Video>
        get() = videos.filterNot { it.id in hiddenVideoIds }

    val activeVideo: Video?
        get() = activeVideoId?.let { id -> videos.find { it.id == id } }

    val showSearchFab: Boolean
        get() = currentRoute is VeloTubeRoute.Home ||
            currentRoute is VeloTubeRoute.Library ||
            currentRoute is VeloTubeRoute.ChannelDetail

    val showMiniPlayer: Boolean
        get() = activeVideoId != null &&
            !isPlayerExpanded &&
            currentRoute !is VeloTubeRoute.Settings

    private val channelsById: Map<String, Channel> by lazy {
        channels.associateBy { it.id }
    }

    private val videosById: Map<String, Video> by lazy {
        visibleVideos.associateBy { it.id }
    }

    fun channelFor(channelId: String): Channel =
        channelsById[channelId] ?: channels.first()

    fun progressFor(videoId: String): Float =
        progressByVideoId[videoId] ?: 0f

    fun continueWatchingVideos(): List<Video> =
        visibleVideos.filter { progressFor(it.id) in 0.05f..0.95f }

    fun watchLaterVideos(): List<Video> =
        watchLaterIds.mapNotNull { id -> videosById[id] }

    fun filteredSubscriptions(): List<Video> = visibleVideos.filter { video ->
        when (activeFilter) {
            FeedFilter.ALL -> true
            FeedFilter.TODAY -> video.isToday
            FeedFilter.UNWATCHED -> progressFor(video.id) < 0.05f
            FeedFilter.FOUR_K_HDR -> video.is4kHdr
            FeedFilter.LONG_FORM -> video.isLongForm
        }
    }

    fun libraryVideoIds(): Set<String> = buildSet {
        addAll(watchLaterIds)
        addAll(likedIds)
        playlists.forEach { addAll(it.videoIds) }
        visibleVideos.filter { progressFor(it.id) > 0f }.forEach { add(it.id) }
    }

    fun searchResults(): List<Video> {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            return when (searchScope) {
                SearchScope.LIBRARY -> {
                    val libIds = libraryVideoIds()
                    visibleVideos.filter { it.id in libIds }
                }
                SearchScope.ALL, SearchScope.YOUTUBE -> visibleVideos
            }
        }
        val localMatches = visibleVideos.filter { video ->
            val channel = channelFor(video.channelId)
            video.title.lowercase().contains(q) ||
                channel.name.lowercase().contains(q) ||
                video.tag.lowercase().contains(q)
        }
        return when (searchScope) {
            SearchScope.LIBRARY -> {
                val libIds = libraryVideoIds()
                localMatches.filter { it.id in libIds }
            }
            SearchScope.YOUTUBE -> remoteSearchResults.ifEmpty { localMatches }
            SearchScope.ALL -> (remoteSearchResults + localMatches).distinctBy { it.id }
        }
    }
}

fun formatTime(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000f)
    value >= 1_000 -> String.format("%.1fK", value / 1_000f)
    else -> value.toString()
}

object SampleData {
    val channels = listOf(
        Channel(
            id = "UCBJycsmduvYEL83R_U4JriQ",
            name = "Marques Brownlee",
            handle = "@mkbhd",
            initials = "MB",
            subscriberCount = "19.8M subscribers",
            accentColor = Color(0xFF7C8CFF)
        ),
        Channel(
            id = "UCVYamHliCI9rw1tHR1xbkfw",
            name = "Dave2D",
            handle = "@Dave2D",
            initials = "D2",
            subscriberCount = "3.7M subscribers",
            accentColor = Color(0xFF38BDF8)
        ),
        Channel(
            id = "UCsXVk37bltHxD1rDPwtNM8Q",
            name = "Kurzgesagt",
            handle = "@kurzgesagt",
            initials = "KG",
            subscriberCount = "23.5M subscribers",
            accentColor = Color(0xFFF59E0B)
        ),
        Channel(
            id = "UCHnyfMqiRRG1u-2MsSQLbXA",
            name = "Veritasium",
            handle = "@veritasium",
            initials = "VT",
            subscriberCount = "17.1M subscribers",
            accentColor = Color(0xFF34D399)
        )
    )

    val videos = listOf(
        Video(
            id = "v1",
            channelId = "UCBJycsmduvYEL83R_U4JriQ",
            title = "Inside Modern Tactile Hardware: Why Matte Surfaces Win",
            durationSec = 24 * 60 + 20,
            initialProgress = 0.42f,
            viewsLabel = "312K views",
            ageLabel = "3h ago",
            isToday = true,
            is4kHdr = true,
            isLongForm = true,
            tag = "4K HDR",
            qualityBadge = "AV1 4K HDR",
            likesCount = 18_400,
            dislikesCount = 210,
            captionLine = "Bead-blasted aluminum diffuses specular glare while preserving micro-texture.",
            artworkGradient = listOf(Color(0xFF28314E), Color(0xFF141927), Color(0xFF3B2846)),
            ambientGlow = Color(0xFF6378FF),
            sponsorSegment = SponsorSegment(startFraction = 0.50f, endFraction = 0.59f)
        ),
        Video(
            id = "v2",
            channelId = "UCVYamHliCI9rw1tHR1xbkfw",
            title = "Tokyo After Rain: 35mm Anamorphic Night Architecture",
            durationSec = 18 * 60 + 45,
            initialProgress = 0.68f,
            viewsLabel = "198K views",
            ageLabel = "7h ago",
            isToday = true,
            is4kHdr = true,
            isLongForm = false,
            tag = "4K HDR",
            qualityBadge = "AV1 4K HDR",
            likesCount = 14_200,
            dislikesCount = 132,
            captionLine = "Wet asphalt acts as a secondary bounce card for sodium vapor highlights.",
            artworkGradient = listOf(Color(0xFF12364C), Color(0xFF0E1726), Color(0xFF2E1A3B)),
            ambientGlow = Color(0xFF38BDF8),
            sponsorSegment = SponsorSegment(startFraction = 0.72f, endFraction = 0.78f)
        ),
        Video(
            id = "v3",
            channelId = "UCsXVk37bltHxD1rDPwtNM8Q",
            title = "Machined Titanium IEMs: Acoustic Decay & Frequency Curves",
            durationSec = 15 * 60 + 40,
            initialProgress = 0.18f,
            viewsLabel = "89K views",
            ageLabel = "1d ago",
            isToday = false,
            is4kHdr = false,
            isLongForm = false,
            tag = "Audio Lab",
            qualityBadge = "VP9 1440p",
            likesCount = 6_840,
            dislikesCount = 94,
            captionLine = "Damping the rear acoustic chamber trims 6 kHz ringing by 4.2 dB.",
            artworkGradient = listOf(Color(0xFF473118), Color(0xFF1C1714), Color(0xFF2C231D)),
            ambientGlow = Color(0xFFF59E0B),
            sponsorSegment = null
        ),
        Video(
            id = "v4",
            channelId = "UCHnyfMqiRRG1u-2MsSQLbXA",
            title = "Dolomites at First Light — 120fps Alpine Aerial Essay",
            durationSec = 30 * 60 + 10,
            initialProgress = 0.0f,
            viewsLabel = "540K views",
            ageLabel = "2d ago",
            isToday = false,
            is4kHdr = true,
            isLongForm = true,
            tag = "4K 120FPS",
            qualityBadge = "AV1 4K 120",
            likesCount = 42_900,
            dislikesCount = 308,
            captionLine = "Alpenglow crosses the eastern ridgeline in less than four minutes.",
            artworkGradient = listOf(Color(0xFF153E36), Color(0xFF0E1D24), Color(0xFF1E2B44)),
            ambientGlow = Color(0xFF34D399),
            sponsorSegment = SponsorSegment(startFraction = 0.24f, endFraction = 0.31f)
        )
    )

    val playlists = listOf(
        Playlist(id = "p1", name = "Design & Tech", videoIds = listOf("v1", "v2")),
        Playlist(id = "p2", name = "Audio & IEMs", videoIds = listOf("v3")),
        Playlist(id = "p3", name = "Offline Queue", videoIds = listOf("v4"))
    )

    val comments = mapOf(
        "v1" to listOf(
            VideoComment(
                id = "cm1",
                author = "Maya Lin",
                age = "1h ago",
                text = "The macro breakdown of bead-blasted vs. satin anodizing at 11:20 is spot on."
            ),
            VideoComment(
                id = "cm2",
                author = "Devon K.",
                age = "2h ago",
                text = "Finally a hardware review that measures surface reflectance instead of guessing."
            )
        ),
        "v2" to listOf(
            VideoComment(
                id = "cm3",
                author = "Kenji Sato",
                age = "4h ago",
                text = "Those halation highlights on the Shinjuku crosswalks look straight out of 1995."
            )
        ),
        "v3" to listOf(
            VideoComment(
                id = "cm4",
                author = "Aria Patel",
                age = "12h ago",
                text = "Appreciate the waterfall decay plot alongside the raw frequency response."
            )
        ),
        "v4" to listOf(
            VideoComment(
                id = "cm5",
                author = "Luca Moretti",
                age = "1d ago",
                text = "Watching this on an OLED at 120 Hz is unreal. Incredible color grading."
            )
        )
    )
}
