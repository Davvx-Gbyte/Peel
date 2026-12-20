package com.aistudio.peelwall.rkvtzp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aistudio.peelwall.rkvtzp.R

@Composable
fun FloatingWallDock(
    isCompact: Boolean,
    isDrawerOpen: Boolean,
    isBackdropOpen: Boolean,
    isStudioMode: Boolean,
    isSettingsOpen: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenBackdrop: () -> Unit,
    onToggleStudio: () -> Unit,
    onReplayRipple: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)

    if (isCompact) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            tonalElevation = 8.dp,
            modifier = modifier
                .navigationBarsPadding()
                .padding(bottom = 12.dp, start = 14.dp, end = 14.dp)
                .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockPrimaryPill(
                    icon = Icons.Rounded.Layers,
                    label = stringResource(R.string.tab_builtin_stickers),
                    active = isDrawerOpen,
                    contentDesc = stringResource(R.string.cd_dock_stickers),
                    tag = "dock_stickers_button",
                    onClick = onOpenDrawer
                )
                DockIconPill(
                    icon = Icons.Rounded.Wallpaper,
                    active = isBackdropOpen,
                    contentDesc = stringResource(R.string.cd_dock_backdrop),
                    tag = "dock_backdrop_button",
                    onClick = onOpenBackdrop
                )
                DockIconPill(
                    icon = Icons.Rounded.RadioButtonChecked,
                    active = isStudioMode,
                    contentDesc = stringResource(R.string.cd_dock_studio),
                    tag = "dock_studio_button",
                    onClick = onToggleStudio
                )
                DockIconPill(
                    icon = Icons.Rounded.Waves,
                    active = false,
                    contentDesc = stringResource(R.string.cd_dock_replay),
                    tag = "dock_replay_button",
                    onClick = onReplayRipple
                )
                DockIconPill(
                    icon = Icons.Rounded.Settings,
                    active = isSettingsOpen,
                    contentDesc = "Open Settings",
                    tag = "dock_settings_button",
                    onClick = onOpenSettings
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = containerColor,
            tonalElevation = 8.dp,
            modifier = modifier
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
                .shadow(16.dp, RoundedCornerShape(32.dp))
        ) {
            Column(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DockIconPill(Icons.Rounded.Layers, isDrawerOpen, stringResource(R.string.cd_dock_stickers), "dock_stickers_button", onOpenDrawer)
                DockIconPill(Icons.Rounded.Wallpaper, isBackdropOpen, stringResource(R.string.cd_dock_backdrop), "dock_backdrop_button", onOpenBackdrop)
                DockIconPill(Icons.Rounded.RadioButtonChecked, isStudioMode, stringResource(R.string.cd_dock_studio), "dock_studio_button", onToggleStudio)
                DockIconPill(Icons.Rounded.Waves, false, stringResource(R.string.cd_dock_replay), "dock_replay_button", onReplayRipple)
                DockIconPill(Icons.Rounded.Settings, isSettingsOpen, "Open Settings", "dock_settings_button", onOpenSettings)
            }
        }
    }
}

@Composable
private fun DockPrimaryPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    val bg = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val fg = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = contentDesc, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun DockIconPill(
    icon: ImageVector,
    active: Boolean,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    val bg = if (active) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent
    val fg = if (active) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier.testTag(tag)
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = contentDesc, tint = fg, modifier = Modifier.size(22.dp))
        }
    }
}
