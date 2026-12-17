package com.velotube.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.velotube.MainActivity
import com.velotube.data.VeloTubeLocalStore

@OptIn(UnstableApi::class)
object VeloTubePlayerHost {
    @Volatile
    private var sharedPlayer: ExoPlayer? = null

    @Volatile
    private var sharedTrackSelector: VeloTubeTrackSelector? = null

    @Volatile
    var currentVideoId: String? = null

    fun getTrackSelector(): VeloTubeTrackSelector? = sharedTrackSelector

    fun getOrCreatePlayer(context: Context): ExoPlayer {
        return sharedPlayer ?: synchronized(this) {
            sharedPlayer ?: run {
                val appCtx = context.applicationContext
                val loadControl = DefaultLoadControl.Builder()
                    .setBufferDurationsMs(2_500, 30_000, 350, 900)
                    .build()
                val selector = VeloTubeTrackSelector(appCtx).also { sharedTrackSelector = it }
                ExoPlayer.Builder(appCtx)
                    .setTrackSelector(selector)
                    .setLoadControl(loadControl)
                    .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(C.USAGE_MEDIA)
                            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                            .build(),
                        true
                    )
                    .setHandleAudioBecomingNoisy(true)
                    .build()
                    .also { player ->
                        player.addListener(object : Player.Listener {
                            override fun onIsPlayingChanged(isPlaying: Boolean) {
                                if (!isPlaying) persistCurrentPosition(player)
                            }
                            override fun onPlaybackStateChanged(playbackState: Int) {
                                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                                    persistCurrentPosition(player)
                                }
                            }
                        })
                        sharedPlayer = player
                    }
            }
        }
    }

    fun persistCurrentPosition(player: ExoPlayer? = sharedPlayer) {
        val p = player ?: return
        val vid = currentVideoId ?: return
        val pos = p.currentPosition
        val dur = p.duration
        if (pos > 0L) {
            VeloTubeLocalStore.saveWatchPosition(vid, pos, dur)
        }
    }

    fun isActivelyPlaying(): Boolean {
        val p = sharedPlayer ?: return false
        return p.isPlaying || (p.playWhenReady && p.playbackState != ExoPlayer.STATE_IDLE && p.playbackState != ExoPlayer.STATE_ENDED)
    }

    fun ensureServiceStarted(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            appCtx.startService(Intent(appCtx, VeloTubePlaybackService::class.java))
        }
    }
}

@OptIn(UnstableApi::class)
class VeloTubePlaybackService : MediaSessionService() {
    companion object {
        private val TRUSTED_SYSTEM_PACKAGES = setOf(
            "com.android.systemui",
            "com.google.android.projection.gearhead",
            "com.google.android.wearable.app",
            "com.android.bluetooth",
            "com.google.android.bluetooth",
            "com.android.bluetoothmidiservice"
        )
    }

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = VeloTubePlayerHost.getOrCreatePlayer(this)
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPi = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPi)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    if (controller.uid == Process.myUid()) {
                        return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
                    }
                    val isTrustedSystemController = controller.uid == Process.SYSTEM_UID ||
                        controller.packageName in TRUSTED_SYSTEM_PACKAGES
                    if (!isTrustedSystemController) {
                        return MediaSession.ConnectionResult.reject()
                    }
                    val restrictedPlayerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                        .buildUpon()
                        .remove(Player.COMMAND_SET_MEDIA_ITEM)
                        .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
                        .remove(Player.COMMAND_SET_MEDIA_ITEMS_METADATA)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailablePlayerCommands(restrictedPlayerCommands)
                        .build()
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        VeloTubePlayerHost.persistCurrentPosition()
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        VeloTubePlayerHost.persistCurrentPosition()
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}
