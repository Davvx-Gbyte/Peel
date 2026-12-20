package com.aistudio.peelwall.rkvtzp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DiscFull
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.AppWidgetProviderItem
import com.aistudio.peelwall.rkvtzp.data.BuiltinWidgetType
import com.aistudio.peelwall.rkvtzp.data.InstalledAppItem
import com.aistudio.peelwall.rkvtzp.ui.theme.StickerBorderWhite
import com.aistudio.peelwall.rkvtzp.widgets.WidgetHostBridge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerDrawerSheet(
    appWidgetProviders: List<AppWidgetProviderItem>,
    installedApps: List<InstalledAppItem>,
    isLoadingWidgets: Boolean,
    widgetHostBridge: WidgetHostBridge,
    onDismiss: () -> Unit,
    onAddBuiltinSticker: (BuiltinWidgetType) -> Unit,
    onAddAppShortcutSticker: (InstalledAppItem) -> Unit,
    onRequestAppWidget: (AppWidgetProviderItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    val drawerStickers = remember { BuiltinWidgetType.entries.filter { it.showInDrawer } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.drawer_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.drawer_tap_to_place),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Stickers") },
                    modifier = Modifier.testTag("drawer_tab_stickers")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Apps") },
                    modifier = Modifier.testTag("drawer_tab_apps")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        val suffix = if (appWidgetProviders.isNotEmpty()) " (${appWidgetProviders.size})" else ""
                        Text("Widgets$suffix")
                    },
                    modifier = Modifier.testTag("drawer_tab_app_widgets")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(390.dp)
                    ) {
                        items(drawerStickers, key = { it.name }) { type ->
                            StickerPreviewTile(
                                type = type,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAddBuiltinSticker(type)
                                }
                            )
                        }
                    }
                }
                1 -> {
                    Box(modifier = Modifier.fillMaxWidth().height(390.dp)) {
                        if (isLoadingWidgets && installedApps.isEmpty()) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else if (installedApps.isEmpty()) {
                            Text(
                                text = "No launchable apps discovered.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 86.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 28.dp)
                            ) {
                                items(installedApps, key = { it.packageName }) { app ->
                                    AppIconTile(
                                        app = app,
                                        widgetHostBridge = widgetHostBridge,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAddAppShortcutSticker(app)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxWidth().height(390.dp)) {
                        when {
                            isLoadingWidgets && appWidgetProviders.isEmpty() -> {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }
                            appWidgetProviders.isEmpty() -> {
                                Column(
                                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Widgets,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.no_app_widgets_found),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 28.dp)
                                ) {
                                    items(appWidgetProviders, key = { it.providerComponent }) { item ->
                                        AppWidgetRowCard(
                                            item = item,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRequestAppWidget(item)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconTile(
    app: InstalledAppItem,
    widgetHostBridge: WidgetHostBridge,
    onClick: () -> Unit
) {
    val iconBmp = remember(app.packageName) {
        runCatching { widgetHostBridge.loadAppIcon(app.packageName)?.toBitmap(128, 128)?.asImageBitmap() }.getOrNull()
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("drawer_app_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (iconBmp != null) {
            Image(
                bitmap = iconBmp,
                contentDescription = app.label,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
            )
        } else {
            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StickerPreviewTile(
    type: BuiltinWidgetType,
    onClick: () -> Unit
) {
    val (icon, tilt, subtitle) = when (type) {
        BuiltinWidgetType.CLOCK -> Triple(Icons.Rounded.Schedule, -2.5f, "Live dial")
        BuiltinWidgetType.WEATHER -> Triple(Icons.Rounded.WbSunny, 2.2f, "Mood card")
        BuiltinWidgetType.VINYL -> Triple(Icons.Rounded.Album, -1.8f, "Cover art disc")
        BuiltinWidgetType.CD -> Triple(Icons.Rounded.DiscFull, 2.1f, "Holo CD cover")
        BuiltinWidgetType.NOTE -> Triple(Icons.Rounded.StickyNote2, 2.6f, "Links & notes")
        BuiltinWidgetType.BATTERY -> Triple(Icons.Rounded.BatteryChargingFull, -2.2f, "Live charge")
        BuiltinWidgetType.POLAROID -> Triple(Icons.Rounded.PhotoCamera, 1.9f, "Film frame")
        BuiltinWidgetType.PHOTO_CUTOUT -> Triple(Icons.Rounded.ContentCut, -2.0f, "ML Kit cutout")
        BuiltinWidgetType.FOCUS -> Triple(Icons.Rounded.Timer, -1.4f, "25 min timer")
        BuiltinWidgetType.VOICE -> Triple(Icons.Rounded.Mic, 2.4f, "2× tap record")
        BuiltinWidgetType.NOTIFICATIONS -> Triple(Icons.Rounded.NotificationsActive, -1.9f, "Live alerts")
        BuiltinWidgetType.DAILY_RESUME -> Triple(Icons.Rounded.AutoAwesome, 1.8f, "AI gradient")
        BuiltinWidgetType.TUTORIAL -> Triple(Icons.Rounded.AutoAwesome, 0f, "Guide")
    }
    val accent = Color(type.accentHex)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .rotate(tilt)
            .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.28f))
            .clip(RoundedCornerShape(22.dp))
            .background(StickerBorderWhite)
            .clickable(onClick = onClick)
            .padding(5.dp)
            .testTag("drawer_sticker_${type.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(
                    Brush.linearGradient(listOf(accent.copy(alpha = 0.92f), accent.copy(alpha = 0.68f)))
                )
                .padding(11.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF14111E),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF14111E).copy(alpha = 0.72f)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF14111E).copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp))
                    .background(Color.White.copy(alpha = 0.75f))
            )
        }
    }
}

@Composable
private fun AppWidgetRowCard(
    item: AppWidgetProviderItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().testTag("app_widget_item_${item.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.appName} · ${item.minWidthDp}×${item.minHeightDp}dp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
