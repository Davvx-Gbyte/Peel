package com.aistudio.peelwall.rkvtzp.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun TutorialGuideDialog(
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    val guideSummary = buildString {
        appendLine("PeelWall v1.0.0 Quick Guide")
        appendLine("• Drag the curled corner to peel & remove any sticker")
        appendLine("• Two-finger pinch to resize & twist to rotate stickers")
        appendLine("• Drop one sticker onto another to build a swipeable stack")
        appendLine("• Swipe up the bottom arrow to open the Sticker Drawer")
        appendLine("• Voice sticker: 2× tap to record, tap to play, hold to delete")
        appendLine("• Hold power button or use Live Blur shortcut for instant GPU blur")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("PeelWall Guide")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TutorialRow(Icons.Rounded.TouchApp, "Pull the curled corner to peel off")
                TutorialRow(Icons.Rounded.Gesture, "Two-finger pinch to resize & rotate")
                TutorialRow(Icons.Rounded.Layers, "Drop stickers together to stack")
                TutorialRow(Icons.Rounded.SwipeUp, "Swipe up bottom arrow for drawer")
                TutorialRow(Icons.Rounded.Mic, "Voice: 2× tap record · hold delete")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("PeelWall Guide", guideSummary))
                    onCopied()
                },
                modifier = Modifier.testTag("tutorial_copy_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("tutorial_got_it_button")
            ) {
                Text("Got it")
            }
        }
    )
}

@Composable
private fun TutorialRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}
