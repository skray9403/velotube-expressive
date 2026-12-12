package com.velotube.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.velotube.MainActivity

@OptIn(UnstableApi::class)
object VeloTubePlayerHost {
    @Volatile
    private var sharedPlayer: ExoPlayer? = null

    fun getOrCreatePlayer(context: Context): ExoPlayer {
        return sharedPlayer ?: synchronized(this) {
            sharedPlayer ?: run {
                val appCtx = context.applicationContext
                val loadControl = DefaultLoadControl.Builder()
                    .setBufferDurationsMs(2_500, 30_000, 350, 900)
                    .build()
                ExoPlayer.Builder(appCtx)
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
                    .also { sharedPlayer = it }
            }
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
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}
