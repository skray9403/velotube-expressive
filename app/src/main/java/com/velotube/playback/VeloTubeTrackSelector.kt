package com.velotube.playback

import android.content.Context
import android.net.ConnectivityManager
import android.util.Pair
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.trackselection.ExoTrackSelection

@OptIn(UnstableApi::class)
class VeloTubeTrackSelector(private val appContext: Context) : DefaultTrackSelector(appContext) {

    @Volatile
    var preferHighestAudioOnWifi: Boolean = true

    private fun isMeteredNetwork(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        return cm?.isActiveNetworkMetered ?: false
    }

    override fun selectAudioTrack(
        mappedTrackInfo: MappedTrackInfo,
        rendererFormatSupports: Array<out Array<out IntArray>>,
        rendererMixedMimeTypeAdaptationSupports: IntArray,
        params: Parameters
    ): Pair<ExoTrackSelection.Definition, Int>? {
        val base = super.selectAudioTrack(
            mappedTrackInfo,
            rendererFormatSupports,
            rendererMixedMimeTypeAdaptationSupports,
            params
        ) ?: return null

        val trackGroup = base.first.group
        if (trackGroup.length <= 1) return base

        val formats = (0 until trackGroup.length).map { trackGroup.getFormat(it) }
        val metered = isMeteredNetwork()
        val chosenIndex = when {
            metered -> {
                // Prefer efficient ~128kbps Opus/AAC on mobile data
                formats.indices.minByOrNull { idx ->
                    val br = formats[idx].bitrate.takeIf { it > 0 } ?: 128_000
                    kotlin.math.abs(br - 128_000)
                } ?: 0
            }
            preferHighestAudioOnWifi -> {
                formats.indices.maxByOrNull { formats[it].bitrate } ?: 0
            }
            else -> return base
        }

        return Pair(ExoTrackSelection.Definition(trackGroup, chosenIndex), base.second)
    }

    fun applyDashVideoConstraint(maxHeight: Int?, preferredMimeType: String?) {
        val builder = buildUponParameters()
        if (maxHeight != null && maxHeight > 0) {
            builder.setMaxVideoSize(Int.MAX_VALUE, maxHeight)
            builder.setMinVideoSize(0, (maxHeight - 24).coerceAtLeast(0))
        } else {
            builder.clearVideoSizeConstraints()
        }
        if (!preferredMimeType.isNullOrBlank()) {
            builder.setPreferredVideoMimeType(preferredMimeType)
        } else {
            builder.setPreferredVideoMimeType(null)
        }
        setParameters(builder)
    }
}
