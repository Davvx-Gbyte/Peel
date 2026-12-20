package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.PeelWallScreen
import com.example.ui.WallViewModel
import com.example.ui.theme.PeelWallTheme
import com.example.widgets.BlurHelper

/**
 * Translucent shortcut & Power-Button Assist Activity that natively blurs
 * whatever app the user was just viewing via Android's GPU blur-behind API,
 * bursts the AGSL ripple immediately, and hides the bottom swipe arrow/dock.
 */
class BlurOverlayActivity : ComponentActivity() {

    private val viewModel: WallViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BlurHelper.applyWindowBlurBehind(this, blurRadiusPx = 68)
        viewModel.setLaunchMode(isLiveBlurOverlay = true, isShortcutLaunch = true)
        viewModel.triggerRipple()

        setContent {
            PeelWallTheme {
                PeelWallScreen(
                    viewModel = viewModel,
                    isLiveBlurOverlay = true,
                    onExitOverlay = { finish() }
                )
            }
        }
    }
}
