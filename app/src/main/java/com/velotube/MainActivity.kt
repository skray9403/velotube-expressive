package com.velotube

import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.velotube.data.NewPipeEngine
import com.velotube.data.PoTokenManager
import com.velotube.data.VeloTubeLocalStore
import com.velotube.playback.PictureInPictureCompat
import com.velotube.data.VeloTubeMediaCache
import com.velotube.playback.VeloTubePlayerHost
import com.velotube.ui.VeloTubeApp
import com.velotube.ui.theme.VeloTubeExpressiveTheme

class MainActivity : ComponentActivity() {
    private var isInSystemPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VeloTubeMediaCache.init(applicationContext)
        NewPipeEngine.initAuthPersistence(applicationContext)
        VeloTubeLocalStore.init(applicationContext)
        PoTokenManager.init(applicationContext)
        // Enable 10-bit HDR output on HDR-capable OLED displays (Pixel 8a)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.colorMode = ActivityInfo.COLOR_MODE_HDR
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.colorMode = ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            VeloTubeExpressiveTheme(darkTheme = true, dynamicColor = false) {
                VeloTubeApp(isInSystemPip = isInSystemPip)
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S && VeloTubePlayerHost.isActivelyPlaying()) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setSeamlessResizeEnabled(true)
                        }
                    }
                    .build()
                PictureInPictureCompat.enterSafe(this, params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInSystemPip = isInPictureInPictureMode
    }
}
