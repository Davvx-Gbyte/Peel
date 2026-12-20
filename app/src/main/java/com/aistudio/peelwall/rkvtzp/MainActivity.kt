package com.aistudio.peelwall.rkvtzp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aistudio.peelwall.rkvtzp.ui.PeelWallScreen
import com.aistudio.peelwall.rkvtzp.ui.WallViewModel
import com.aistudio.peelwall.rkvtzp.ui.theme.PeelWallTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WallViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isShortcut = handleShortcutIntent(intent)
        viewModel.setLaunchMode(isLiveBlurOverlay = false, isShortcutLaunch = isShortcut)

        if (intent?.action == "com.aistudio.peelwall.rkvtzp.action.OPEN_INSTANT_RIPPLE") {
            // Instant Ripple shortcut bursts immediately (0 ms delay)
            viewModel.triggerRipple()
        } else {
            // Standard launch triggers the AGSL chromatic ripple after 1 second
            viewModel.triggerRippleDelayed(1000L)
        }

        setContent {
            PeelWallTheme {
                PeelWallScreen(
                    viewModel = viewModel,
                    isLiveBlurOverlay = false
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val isShortcut = handleShortcutIntent(intent)
        viewModel.setLaunchMode(isLiveBlurOverlay = false, isShortcutLaunch = isShortcut)
        if (intent.action == "com.aistudio.peelwall.rkvtzp.action.OPEN_INSTANT_RIPPLE") {
            viewModel.triggerRipple()
        } else {
            viewModel.triggerRippleDelayed(1000L)
        }
    }

    private fun handleShortcutIntent(intent: Intent?): Boolean {
        return when (intent?.action) {
            "com.aistudio.peelwall.rkvtzp.action.OPEN_RIPPLE_STUDIO" -> {
                viewModel.openStudioMode()
                true
            }
            "com.aistudio.peelwall.rkvtzp.action.OPEN_STICKER_DRAWER" -> {
                viewModel.openDrawer()
                true
            }
            "com.aistudio.peelwall.rkvtzp.action.OPEN_INSTANT_RIPPLE" -> true
            else -> false
        }
    }
}
