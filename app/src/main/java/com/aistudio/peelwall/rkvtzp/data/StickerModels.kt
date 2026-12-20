package com.aistudio.peelwall.rkvtzp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.services.RootStatus
import java.util.UUID

enum class StickerKind {
    BUILTIN,
    APP_WIDGET,
    APP_SHORTCUT
}

enum class BuiltinWidgetType(
    val displayName: String,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
    val accentHex: Long,
    val showInDrawer: Boolean = true
) {
    CLOCK("Clock", 174, 152, 0xFF7C4DFF),
    WEATHER("Weather", 168, 152, 0xFF00BFA5),
    VINYL("Vinyl", 184, 148, 0xFFFF6E6E),
    CD("CD Disc", 156, 156, 0xFF80D8FF),
    NOTE("Note", 184, 134, 0xFFFFD54F),
    BATTERY("Battery", 142, 142, 0xFF40C4FF),
    POLAROID("Polaroid", 160, 184, 0xFFFFAB91),
    PHOTO_CUTOUT("Photo Cutout", 168, 176, 0xFFFF80AB),
    FOCUS("Focus", 164, 148, 0xFFAEEA00),
    VOICE("Voice Memo", 172, 134, 0xFFFF5252),
    NOTIFICATIONS("Notifications", 192, 152, 0xFF69F0AE),
    DAILY_RESUME("Daily Resume", 206, 156, 0xFFB388FF),
    TUTORIAL("Tutorial", 168, 108, 0xFF64FFDA, showInDrawer = false)
}

enum class BackdropSource {
    PRESET,
    PHOTO_FILE
}

enum class WallPreset(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    SUNSET("sunset", "Sunset"),
    BOTANICAL("botanical", "Botanical");

    companion object {
        fun fromId(id: String): WallPreset = entries.firstOrNull { it.id == id } ?: AURORA
    }
}

@Entity(tableName = "stickers")
data class StickerRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val stackId: String = id,
    val stackOrder: Int = 0,
    val kind: String = StickerKind.BUILTIN.name,
    val builtinType: String = BuiltinWidgetType.CLOCK.name,
    val appWidgetId: Int? = null,
    val widgetLabel: String? = null,
    val appPackage: String? = null,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.45f,
    val widthDp: Int = 172,
    val heightDp: Int = 152,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val zIndex: Int = 0,
    val accentSeed: Int = 0,
    val noteText: String = "Iced matcha · 4pm",
    val weatherIndex: Int = 0,
    val trackIndex: Int = 0,
    val photoPath: String? = null,
    val cutoutPhotoPath: String? = null,
    val useCutout: Boolean = true,
    val voicePath: String? = null,
    val voiceDurationMs: Long = 0L,
    val showPeelHint: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val stickerKind: StickerKind
        get() = runCatching { StickerKind.valueOf(kind) }.getOrDefault(StickerKind.BUILTIN)

    val widgetType: BuiltinWidgetType
        get() = runCatching { BuiltinWidgetType.valueOf(builtinType) }.getOrDefault(BuiltinWidgetType.CLOCK)
}

data class StickerStack(
    val stackId: String,
    val cards: List<StickerRecord> // Sorted ascending: index 0 is front/top visible card
) {
    val topCard: StickerRecord get() = cards.first()
    val xFraction: Float get() = topCard.xFraction
    val yFraction: Float get() = topCard.yFraction
    val zIndex: Int get() = cards.maxOfOrNull { it.zIndex } ?: 0
    val isStacked: Boolean get() = cards.size > 1
}

data class RippleConfig(
    val originX: Float = 0.5f,
    val originY: Float = 0.48f,
    val radius: Float = 0.88f,
    val height: Float = 0.65f,
    val chromaticAberration: Float = 0.72f,
    val glowIntensity: Float = 0.82f,
    val autoPlayOnOpen: Boolean = true
)

data class BackdropConfig(
    val source: BackdropSource = BackdropSource.PRESET,
    val preset: WallPreset = WallPreset.AURORA,
    val localImagePath: String? = null,
    val blurRadiusDp: Float = 24f
)

data class AppWidgetProviderItem(
    val providerComponent: String,
    val label: String,
    val appName: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val packageName: String,
    val className: String
)

data class InstalledAppItem(
    val packageName: String,
    val label: String
)

data class WallUiState(
    val stacks: List<StickerStack> = emptyList(),
    val rippleConfig: RippleConfig = RippleConfig(),
    val backdropConfig: BackdropConfig = BackdropConfig(),
    val aiConfig: AiConfig = AiConfig(),
    val isGeneratingResume: Boolean = false,
    val isSegmentingPhoto: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isBackdropSheetOpen: Boolean = false,
    val isSettingsSheetOpen: Boolean = false,
    val isTutorialDialogOpen: Boolean = false,
    val isStudioMode: Boolean = false,
    val isShortcutLaunch: Boolean = false,
    val isLiveBlurOverlay: Boolean = false,
    val editingNoteStickerId: String? = null,
    val appWidgetProviders: List<AppWidgetProviderItem> = emptyList(),
    val installedApps: List<InstalledAppItem> = emptyList(),
    val isLoadingWidgets: Boolean = false,
    val rootStatus: RootStatus = RootStatus(hasRoot = false, shizukuInstalled = false),
    val lastRemovedSticker: StickerRecord? = null,
    val copiedStickerTemplate: StickerRecord? = null,
    val snackbarMessage: String? = null,
    val ripplePlayNonce: Int = 0
)
