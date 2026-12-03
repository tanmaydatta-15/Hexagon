package com.tanmaydatta.hexagon

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanmaydatta.hexagon.converter.NextGenImageCodec
import com.tanmaydatta.hexagon.data.local.ThemeModePref
import com.tanmaydatta.hexagon.ui.HexagonApp
import com.tanmaydatta.hexagon.ui.HexagonViewModel
import com.tanmaydatta.hexagon.ui.theme.HexagonTheme

class MainActivity : ComponentActivity() {

    private val echoViewModel: HexagonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NextGenImageCodec.installCoilDecoders(applicationContext)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        setContent {
            val settings by echoViewModel.settings.collectAsStateWithLifecycle()
            val systemInDark = isSystemInDarkTheme()
            val useDarkTheme = when (settings.themeMode) {
                ThemeModePref.SYSTEM -> systemInDark
                ThemeModePref.DARK -> true
                ThemeModePref.LIGHT -> false
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme
                    controller.isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            HexagonTheme(
                darkTheme = useDarkTheme,
                pureBlackAmoled = settings.pureBlackAmoled,
                dynamicColor = settings.dynamicColor,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                reduceAnimation = settings.reduceAnimation,
                disableBlendEffects = settings.disableBlendEffects,
                liquidGlass = settings.liquidGlass,
                glassMode = settings.glassMode,
                springMotion = settings.springMotion,
                adaptiveGlassLuminance = settings.adaptiveGlassLuminance,
                glassHapticsEnabled = settings.glassHapticsEnabled,
                showTotalDuration = settings.showTotalDuration
            ) {
                HexagonApp(
                    viewModel = echoViewModel,
                    onEnterPipMode = { triggerPictureInPicture() }
                )
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Guarantee Compose and Media3 PlayerView immediately re-measure to the new portrait/landscape bounds
        window.decorView.post {
            window.decorView.requestLayout()
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }

    private fun triggerPictureInPicture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val playback = echoViewModel.playbackState.value
        val autoPip = echoViewModel.settings.value.autoPipForVideo
        if (autoPip && playback.isVideoContent && playback.isPlaying) {
            triggerPictureInPicture()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        echoViewModel.setPipMode(isInPictureInPictureMode)
        window.decorView.post {
            window.decorView.requestLayout()
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }
}
