package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppWidgetProviderItem
import com.example.data.BuiltinWidgetType
import com.example.data.InstalledAppItem
import com.example.data.PeelWallDatabase
import com.example.data.RippleConfig
import com.example.data.StickerKind
import com.example.data.StickerRecord
import com.example.data.StickerRepository
import com.example.data.WallPreferencesRepository
import com.example.data.WallPreset
import com.example.data.WallUiState
import com.example.services.AiConfig
import com.example.services.AiResumeClient
import com.example.services.AiResumeResult
import com.example.services.DailyResumeScheduler
import com.example.services.PowerToolsBridge
import com.example.services.SubjectCutoutHelper
import com.example.widgets.BlurHelper
import com.example.widgets.WidgetHostBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class WallViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = PeelWallDatabase.getInstance(application)
    val prefsRepository = WallPreferencesRepository(application)
    val stickerRepository = StickerRepository(database.stickerDao(), prefsRepository)
    val widgetHostBridge = WidgetHostBridge(application)

    private val _uiState = MutableStateFlow(WallUiState())
    val uiState: StateFlow<WallUiState> = _uiState.asStateFlow()

    private var pendingWidgetId: Int? = null
    private var pendingWidgetItem: AppWidgetProviderItem? = null

    init {
        viewModelScope.launch {
            stickerRepository.seedDefaultStickersIfFirstLaunch()
        }
        viewModelScope.launch {
            val status = PowerToolsBridge.detectCapabilities(appContext)
            _uiState.update { it.copy(rootStatus = status) }
        }
        viewModelScope.launch {
            combine(
                stickerRepository.stacksFlow,
                prefsRepository.rippleConfig,
                prefsRepository.backdropConfig,
                prefsRepository.aiConfig
            ) { stacks, ripple, backdrop, ai ->
                listOf(stacks, ripple, backdrop, ai)
            }.collect { values ->
                @Suppress("UNCHECKED_CAST")
                val stacks = values[0] as List<com.example.data.StickerStack>
                val ripple = values[1] as RippleConfig
                val backdrop = values[2] as com.example.data.BackdropConfig
                val ai = values[3] as AiConfig
                _uiState.update { state ->
                    state.copy(
                        stacks = stacks,
                        rippleConfig = if (state.isStudioMode) state.rippleConfig else ripple,
                        backdropConfig = backdrop,
                        aiConfig = ai
                    )
                }
            }
        }
    }

    fun setLaunchMode(isLiveBlurOverlay: Boolean, isShortcutLaunch: Boolean) {
        _uiState.update {
            it.copy(
                isLiveBlurOverlay = isLiveBlurOverlay,
                isShortcutLaunch = isShortcutLaunch
            )
        }
    }

    fun triggerRipple() {
        _uiState.update { it.copy(ripplePlayNonce = it.ripplePlayNonce + 1) }
    }

    fun triggerRippleDelayed(delayMs: Long = 1000L) {
        viewModelScope.launch {
            delay(delayMs)
            triggerRipple()
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun openDrawer() {
        _uiState.update {
            it.copy(
                isDrawerOpen = true,
                isBackdropSheetOpen = false,
                isSettingsSheetOpen = false,
                isStudioMode = false
            )
        }
        loadInstalledCatalogs()
    }

    fun closeDrawer() {
        _uiState.update { it.copy(isDrawerOpen = false) }
    }

    fun openBackdropSheet() {
        _uiState.update {
            it.copy(
                isBackdropSheetOpen = true,
                isDrawerOpen = false,
                isSettingsSheetOpen = false,
                isStudioMode = false
            )
        }
    }

    fun closeBackdropSheet() {
        _uiState.update { it.copy(isBackdropSheetOpen = false) }
    }

    fun openSettingsSheet() {
        _uiState.update {
            it.copy(
                isSettingsSheetOpen = true,
                isDrawerOpen = false,
                isBackdropSheetOpen = false,
                isStudioMode = false
            )
        }
        viewModelScope.launch {
            val status = PowerToolsBridge.detectCapabilities(appContext)
            _uiState.update { it.copy(rootStatus = status) }
        }
    }

    fun closeSettingsSheet() {
        _uiState.update { it.copy(isSettingsSheetOpen = false) }
    }

    fun openTutorialAndConsumeSticker() {
        viewModelScope.launch {
            stickerRepository.dismissTutorialSticker()
            _uiState.update { it.copy(isTutorialDialogOpen = true) }
        }
    }

    fun closeTutorialDialog() {
        _uiState.update { it.copy(isTutorialDialogOpen = false) }
    }

    fun openStudioMode() {
        _uiState.update {
            it.copy(
                isStudioMode = true,
                isDrawerOpen = false,
                isBackdropSheetOpen = false,
                isSettingsSheetOpen = false
            )
        }
    }

    fun toggleStudioMode() {
        if (_uiState.value.isStudioMode) saveAndCloseStudio() else openStudioMode()
    }

    fun updateStudioRippleConfig(config: RippleConfig, pulseNow: Boolean) {
        _uiState.update {
            it.copy(
                rippleConfig = config,
                ripplePlayNonce = if (pulseNow) it.ripplePlayNonce + 1 else it.ripplePlayNonce
            )
        }
    }

    fun resetStudioRippleConfig() {
        _uiState.update {
            it.copy(
                rippleConfig = RippleConfig(),
                ripplePlayNonce = it.ripplePlayNonce + 1
            )
        }
    }

    fun saveAndCloseStudio() {
        val current = _uiState.value.rippleConfig
        viewModelScope.launch { prefsRepository.saveRippleConfig(current) }
        _uiState.update {
            it.copy(
                isStudioMode = false,
                snackbarMessage = "Ripple spot saved",
                ripplePlayNonce = it.ripplePlayNonce + 1
            )
        }
    }

    fun addBuiltinSticker(type: BuiltinWidgetType) {
        viewModelScope.launch {
            val jitterX = 0.28f + Random.nextFloat() * 0.44f
            val jitterY = 0.26f + Random.nextFloat() * 0.40f
            stickerRepository.addBuiltinSticker(type, jitterX, jitterY)
            _uiState.update {
                it.copy(
                    isDrawerOpen = false,
                    snackbarMessage = "${type.displayName} sticker placed"
                )
            }
        }
    }

    fun addAppShortcutSticker(app: InstalledAppItem) {
        viewModelScope.launch {
            stickerRepository.addAppShortcutSticker(app.packageName, app.label)
            _uiState.update {
                it.copy(
                    isDrawerOpen = false,
                    snackbarMessage = "${app.label} pinned as sticker"
                )
            }
        }
    }

    fun copySticker(record: StickerRecord) {
        _uiState.update {
            it.copy(
                copiedStickerTemplate = record,
                snackbarMessage = "Sticker copied"
            )
        }
    }

    fun pasteCopiedSticker() {
        val template = _uiState.value.copiedStickerTemplate ?: return
        viewModelScope.launch {
            stickerRepository.pasteStickerCopy(template)
            _uiState.update { it.copy(snackbarMessage = "Sticker pasted") }
        }
    }

    fun loadInstalledCatalogs() {
        if (_uiState.value.isLoadingWidgets) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoadingWidgets = true) }
            val providers = widgetHostBridge.queryInstalledProviders()
            val apps = widgetHostBridge.queryLaunchableApps()
            _uiState.update {
                it.copy(
                    appWidgetProviders = providers,
                    installedApps = apps,
                    isLoadingWidgets = false
                )
            }
        }
    }

    sealed class WidgetBindStep {
        data object BoundReady : WidgetBindStep()
        data class LaunchBindIntent(val appWidgetId: Int, val component: ComponentName) : WidgetBindStep()
        data class LaunchConfigureIntent(val appWidgetId: Int, val providerComponent: String) : WidgetBindStep()
        data object Failed : WidgetBindStep()
    }

    fun prepareAppWidget(item: AppWidgetProviderItem): WidgetBindStep {
        val widgetId = widgetHostBridge.allocateId() ?: return WidgetBindStep.Failed
        val component = ComponentName.unflattenFromString(item.providerComponent)
            ?: run {
                widgetHostBridge.deleteId(widgetId)
                return WidgetBindStep.Failed
            }
        pendingWidgetId = widgetId
        pendingWidgetItem = item

        val bound = widgetHostBridge.tryBindSilently(widgetId, component)
        if (!bound) {
            return WidgetBindStep.LaunchBindIntent(widgetId, component)
        }
        val info = widgetHostBridge.getBoundProviderInfo(widgetId)
        return if (info?.configure != null) {
            WidgetBindStep.LaunchConfigureIntent(widgetId, item.providerComponent)
        } else {
            finalizePendingWidget()
            WidgetBindStep.BoundReady
        }
    }

    fun onWidgetBindResult(success: Boolean): WidgetBindStep {
        val widgetId = pendingWidgetId ?: return WidgetBindStep.Failed
        val item = pendingWidgetItem ?: return WidgetBindStep.Failed
        if (!success) {
            widgetHostBridge.deleteId(widgetId)
            pendingWidgetId = null
            pendingWidgetItem = null
            _uiState.update { it.copy(snackbarMessage = "Could not bind widget") }
            return WidgetBindStep.Failed
        }
        val info = widgetHostBridge.getBoundProviderInfo(widgetId)
        return if (info?.configure != null) {
            WidgetBindStep.LaunchConfigureIntent(widgetId, item.providerComponent)
        } else {
            finalizePendingWidget()
            WidgetBindStep.BoundReady
        }
    }

    fun onWidgetConfigureResult(success: Boolean) {
        val widgetId = pendingWidgetId ?: return
        if (!success) {
            widgetHostBridge.deleteId(widgetId)
            pendingWidgetId = null
            pendingWidgetItem = null
            return
        }
        finalizePendingWidget()
    }

    private fun finalizePendingWidget() {
        val widgetId = pendingWidgetId ?: return
        val item = pendingWidgetItem ?: return
        pendingWidgetId = null
        pendingWidgetItem = null
        viewModelScope.launch {
            stickerRepository.addAppWidgetSticker(
                appWidgetId = widgetId,
                label = item.label,
                minWidthDp = item.minWidthDp,
                minHeightDp = item.minHeightDp
            )
            _uiState.update {
                it.copy(
                    isDrawerOpen = false,
                    snackbarMessage = "${item.label} placed"
                )
            }
        }
    }

    fun bringStackToFront(stackId: String) {
        viewModelScope.launch { stickerRepository.bringStackToFront(stackId) }
    }

    fun updateStackTransform(stackId: String, scale: Float, rotationDeg: Float) {
        viewModelScope.launch { stickerRepository.updateStackTransform(stackId, scale, rotationDeg) }
    }

    fun moveOrMergeStack(
        sourceStackId: String,
        finalXFraction: Float,
        finalYFraction: Float,
        mergeTargetStackId: String?
    ) {
        viewModelScope.launch {
            if (mergeTargetStackId != null && mergeTargetStackId != sourceStackId) {
                val merged = stickerRepository.mergeIntoStack(sourceStackId, mergeTargetStackId)
                if (merged) {
                    _uiState.update { it.copy(snackbarMessage = "Stacked into deck") }
                    return@launch
                }
            }
            stickerRepository.moveStack(sourceStackId, finalXFraction, finalYFraction)
        }
    }

    fun cycleStackNext(stackId: String) {
        viewModelScope.launch { stickerRepository.cycleStackForward(stackId) }
    }

    fun cycleStackPrev(stackId: String) {
        viewModelScope.launch { stickerRepository.cycleStackBackward(stackId) }
    }

    fun unstackTopCard(stackId: String) {
        viewModelScope.launch {
            stickerRepository.unstackTopCard(stackId)
            _uiState.update { it.copy(snackbarMessage = "Popped from stack") }
        }
    }

    fun peelRemoveSticker(record: StickerRecord) {
        viewModelScope.launch {
            val removed = stickerRepository.removeSticker(record.id)
            if (removed != null) {
                _uiState.update {
                    it.copy(
                        lastRemovedSticker = removed,
                        snackbarMessage = "Sticker peeled off"
                    )
                }
            }
        }
    }

    fun undoLastPeel() {
        val last = _uiState.value.lastRemovedSticker ?: return
        viewModelScope.launch {
            stickerRepository.restoreSticker(last)
            _uiState.update { it.copy(lastRemovedSticker = null, snackbarMessage = null) }
        }
    }

    fun commitPendingRemovedWidgetIfAny() {
        val last = _uiState.value.lastRemovedSticker ?: return
        if (last.stickerKind == StickerKind.APP_WIDGET && last.appWidgetId != null) {
            widgetHostBridge.deleteId(last.appWidgetId)
        }
        _uiState.update { it.copy(lastRemovedSticker = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun openNoteEditor(stickerId: String) {
        _uiState.update { it.copy(editingNoteStickerId = stickerId) }
    }

    fun closeNoteEditor() {
        _uiState.update { it.copy(editingNoteStickerId = null) }
    }

    fun saveNoteText(stickerId: String, text: String) {
        viewModelScope.launch {
            stickerRepository.updateNoteText(stickerId, text)
            _uiState.update { it.copy(editingNoteStickerId = null) }
        }
    }

    fun cycleWeather(stickerId: String) {
        viewModelScope.launch { stickerRepository.cycleWeather(stickerId) }
    }

    fun cycleTrack(stickerId: String) {
        viewModelScope.launch { stickerRepository.cycleTrack(stickerId) }
    }

    fun importStickerPhotoWithCutout(stickerId: String, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSegmentingPhoto = true) }
            val result = SubjectCutoutHelper.importAndSegmentPhoto(appContext, uri)
            if (result != null) {
                stickerRepository.updatePhotoCutout(stickerId, result.originalPath, result.cutoutPath)
                _uiState.update {
                    it.copy(
                        isSegmentingPhoto = false,
                        snackbarMessage = result.cutoutError ?: "Cutout sticker created"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(isSegmentingPhoto = false, snackbarMessage = "Could not load photo")
                }
            }
        }
    }

    fun togglePhotoCutoutMode(stickerId: String) {
        viewModelScope.launch { stickerRepository.togglePhotoCutoutMode(stickerId) }
    }

    fun saveVoiceRecording(stickerId: String, path: String?, durationMs: Long) {
        viewModelScope.launch {
            stickerRepository.updateVoiceRecording(stickerId, path, durationMs)
            _uiState.update {
                it.copy(snackbarMessage = if (path == null) "Recording deleted" else "Voice memo saved")
            }
        }
    }

    fun saveAiConfig(config: AiConfig) {
        viewModelScope.launch {
            prefsRepository.saveAiConfig(config)
            DailyResumeScheduler.scheduleDaily(
                appContext,
                config.scheduleEnabled,
                config.scheduleHour,
                config.scheduleMinute
            )
            _uiState.update {
                it.copy(
                    isSettingsSheetOpen = false,
                    snackbarMessage = if (config.scheduleEnabled) "AI & daily alarm saved" else "AI settings saved"
                )
            }
        }
    }

    fun generateDailyResumeNow(config: AiConfig = _uiState.value.aiConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingResume = true) }
            prefsRepository.saveAiConfig(config)
            when (val res = AiResumeClient.generateDailyResume(config)) {
                is AiResumeResult.Success -> {
                    val now = System.currentTimeMillis()
                    prefsRepository.saveLastResume(res.text, now)
                    _uiState.update {
                        it.copy(
                            isGeneratingResume = false,
                            snackbarMessage = "Daily Resume updated"
                        )
                    }
                }
                is AiResumeResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingResume = false,
                            snackbarMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun runRootAction(action: String) {
        viewModelScope.launch {
            val result = when (action) {
                "notif" -> PowerToolsBridge.grantNotificationListener(appContext)
                "assistant" -> PowerToolsBridge.setAsPowerButtonAssistant(appContext)
                "blur" -> PowerToolsBridge.forceEnableWindowBlurs()
                "secure" -> PowerToolsBridge.grantWriteSecureSettings(appContext)
                "screencap" -> {
                    val cap = PowerToolsBridge.captureLiveScreenshotToWall(appContext)
                    if (cap.success) {
                        prefsRepository.saveBackdropPhoto(cap.message)
                    }
                    cap
                }
                else -> return@launch
            }
            _uiState.update {
                it.copy(
                    snackbarMessage = if (action == "screencap" && result.success) {
                        "Screenshot set as wall backdrop"
                    } else {
                        result.message
                    }
                )
            }
        }
    }

    fun selectBackdropPreset(preset: WallPreset) {
        viewModelScope.launch { prefsRepository.saveBackdropPreset(preset) }
    }

    fun updateBlurRadius(radiusDp: Float) {
        _uiState.update { it.copy(backdropConfig = it.backdropConfig.copy(blurRadiusDp = radiusDp)) }
        viewModelScope.launch { prefsRepository.saveBlurRadius(radiusDp) }
    }

    fun importBackdropPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = BlurHelper.copyPhotoToInternalStorage(appContext, uri)
            if (savedPath != null) {
                prefsRepository.saveBackdropPhoto(savedPath)
                _uiState.update { it.copy(snackbarMessage = "Backdrop updated") }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Could not load photo") }
            }
        }
    }
}
