package com.aistudio.peelwall.rkvtzp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.peelwall.rkvtzp.ui.theme.PeelWallTheme

/**
 * Standard Android CREATE_SHORTCUT picker so Key Mapper, Shortcut Launcher,
 * MacroDroid, Tasker, and third-party launchers can bind any PeelWall action.
 */
class ShortcutConfigActivity : ComponentActivity() {

    private data class ShortcutOption(
        val id: String,
        val label: String,
        val subtitle: String,
        val action: String,
        val targetClass: Class<*>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val options = listOf(
            ShortcutOption(
                id = "live_blur",
                label = "Live Blur Overlay",
                subtitle = "Blur active app with instant AGSL ripple",
                action = "com.aistudio.peelwall.rkvtzp.action.OPEN_LIVE_BLUR",
                targetClass = BlurOverlayActivity::class.java
            ),
            ShortcutOption(
                id = "instant_ripple",
                label = "Instant Ripple",
                subtitle = "Open PeelWall and pulse ripple immediately",
                action = "com.aistudio.peelwall.rkvtzp.action.OPEN_INSTANT_RIPPLE",
                targetClass = MainActivity::class.java
            ),
            ShortcutOption(
                id = "ripple_studio",
                label = "Ripple Studio",
                subtitle = "Tune ripple origin, size, height & RGB",
                action = "com.aistudio.peelwall.rkvtzp.action.OPEN_RIPPLE_STUDIO",
                targetClass = MainActivity::class.java
            ),
            ShortcutOption(
                id = "sticker_drawer",
                label = "Sticker Drawer",
                subtitle = "Jump straight into adding stickers & apps",
                action = "com.aistudio.peelwall.rkvtzp.action.OPEN_STICKER_DRAWER",
                targetClass = MainActivity::class.java
            )
        )

        setContent {
            PeelWallTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Pick PeelWall Shortcut", style = MaterialTheme.typography.headlineSmall)
                        options.forEach { option ->
                            ShortcutPickerRow(
                                label = option.label,
                                subtitle = option.subtitle,
                                tag = "shortcut_option_${option.id}"
                            ) {
                                val launchIntent = Intent(this@ShortcutConfigActivity, option.targetClass).apply {
                                    action = option.action
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                }
                                val resultIntent = Intent().apply {
                                    putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntent)
                                    putExtra(Intent.EXTRA_SHORTCUT_NAME, option.label)
                                    putExtra(
                                        Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                                        Intent.ShortcutIconResource.fromContext(
                                            this@ShortcutConfigActivity,
                                            R.drawable.ic_shortcut_blur
                                        )
                                    )
                                }
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutPickerRow(
    label: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
