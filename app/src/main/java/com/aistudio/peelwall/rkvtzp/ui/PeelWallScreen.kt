package com.aistudio.peelwall.rkvtzp.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.peelwall.rkvtzp.BlurOverlayActivity
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.BackdropConfig
import com.aistudio.peelwall.rkvtzp.data.BackdropSource
import com.aistudio.peelwall.rkvtzp.data.WallPreset
import com.aistudio.peelwall.rkvtzp.ui.components.BackdropSheet
import com.aistudio.peelwall.rkvtzp.ui.components.FloatingWallDock
import com.aistudio.peelwall.rkvtzp.ui.components.RippleStudioOverlay
import com.aistudio.peelwall.rkvtzp.ui.components.SettingsSheet
import com.aistudio.peelwall.rkvtzp.ui.components.StickerDrawerSheet
import com.aistudio.peelwall.rkvtzp.ui.components.TutorialGuideDialog
import com.aistudio.peelwall.rkvtzp.ui.shader.RippleShaderLayer
import com.aistudio.peelwall.rkvtzp.ui.shader.computeRippleStickerScale
import com.aistudio.peelwall.rkvtzp.ui.stickers.PeelableStickerStackView
import com.aistudio.peelwall.rkvtzp.widgets.BlurHelper
import kotlin.math.hypot

@Composable
fun PeelWallScreen(
    viewModel: WallViewModel,
    isLiveBlurOverlay: Boolean,
    onExitOverlay: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        viewModel.widgetHostBridge.startListening()
        onDispose { viewModel.widgetHostBridge.stopListening() }
    }

    BackHandler(enabled = uiState.isStudioMode) {
        viewModel.saveAndCloseStudio()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importBackdropPhoto(uri)
    }

    val configureWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetConfigureResult(result.resultCode == Activity.RESULT_OK)
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val next = viewModel.onWidgetBindResult(result.resultCode == Activity.RESULT_OK)
        if (next is WallViewModel.WidgetBindStep.LaunchConfigureIntent) {
            val info = viewModel.widgetHostBridge.getBoundProviderInfo(next.appWidgetId)
            val cfgIntent = info?.let { viewModel.widgetHostBridge.createConfigureIntent(next.appWidgetId, it) }
            if (cfgIntent != null) {
                runCatching { configureWidgetLauncher.launch(cfgIntent) }
                    .onFailure { viewModel.onWidgetConfigureResult(false) }
            } else {
                viewModel.onWidgetConfigureResult(true)
            }
        }
    }

    val rippleProgress = remember { Animatable(0f) }
    var tapOverrideOrigin by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    LaunchedEffect(uiState.ripplePlayNonce) {
        if (uiState.ripplePlayNonce > 0) {
            val isTap = tapOverrideOrigin != null && !uiState.isStudioMode
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (isTap) 880 else 1200,
                    easing = LinearEasing
                )
            )
            tapOverrideOrigin = null
        }
    }

    LaunchedEffect(isLiveBlurOverlay, uiState.backdropConfig.blurRadiusDp) {
        if (isLiveBlurOverlay && context is Activity) {
            val radiusPx = with(density) { (uiState.backdropConfig.blurRadiusDp * 2.2f).dp.toPx() }.toInt()
            BlurHelper.applyWindowBlurBehind(context, radiusPx)
        }
    }

    LaunchedEffect(uiState.snackbarMessage, uiState.lastRemovedSticker) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        val hasUndo = uiState.lastRemovedSticker != null && msg.contains("peeled", ignoreCase = true)
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (hasUndo) context.getString(R.string.undo_action) else null,
            duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && hasUndo) {
            viewModel.undoLastPeel()
        } else if (hasUndo) {
            viewModel.commitPendingRemovedWidgetIfAny()
        }
        viewModel.clearSnackbar()
    }

    val activeRippleConfig = remember(uiState.rippleConfig, tapOverrideOrigin) {
        val override = tapOverrideOrigin
        if (override != null && !uiState.isStudioMode) {
            uiState.rippleConfig.copy(
                originX = override.first,
                originY = override.second,
                radius = (uiState.rippleConfig.radius * 0.72f).coerceIn(0.28f, 0.95f),
                height = (uiState.rippleConfig.height * 0.34f).coerceIn(0.06f, 0.40f),
                chromaticAberration = (uiState.rippleConfig.chromaticAberration * 0.42f).coerceIn(0f, 0.45f),
                glowIntensity = (uiState.rippleConfig.glowIntensity * 0.48f).coerceIn(0f, 0.50f)
            )
        } else {
            uiState.rippleConfig
        }
    }

    var draggingSourceId by remember { mutableStateOf<String?>(null) }
    var mergeTargetId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 600.dp
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        RippleShaderLayer(
            config = activeRippleConfig,
            progress = rippleProgress.value,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uiState.isStudioMode, canvasWidthPx, canvasHeightPx) {
                        detectTapGestures { offset ->
                            if (!uiState.isStudioMode) {
                                tapOverrideOrigin = (offset.x / canvasWidthPx).coerceIn(0.05f, 0.95f) to
                                    (offset.y / canvasHeightPx).coerceIn(0.05f, 0.95f)
                                viewModel.triggerRipple()
                            }
                        }
                    }
            ) {
                if (isLiveBlurOverlay) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.08f)))
                } else {
                    BlurredBackdropLayer(config = uiState.backdropConfig, modifier = Modifier.fillMaxSize())
                }

                uiState.stacks.forEach { stack ->
                    val waveScale = computeRippleStickerScale(
                        stickerXFraction = stack.xFraction,
                        stickerYFraction = stack.yFraction,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        config = activeRippleConfig,
                        progress = rippleProgress.value
                    )
                    PeelableStickerStackView(
                        stack = stack,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        rippleScaleMultiplier = waveScale,
                        isMergeTarget = mergeTargetId == stack.stackId && draggingSourceId != stack.stackId,
                        isStudioMode = uiState.isStudioMode,
                        aiConfig = uiState.aiConfig,
                        isGeneratingResume = uiState.isGeneratingResume,
                        isSegmentingPhoto = uiState.isSegmentingPhoto,
                        widgetHostBridge = viewModel.widgetHostBridge,
                        onBringToFront = { viewModel.bringStackToFront(stack.stackId) },
                        onDragMoved = { cx, cy ->
                            draggingSourceId = stack.stackId
                            mergeTargetId = findNearestMergeTarget(
                                sourceStackId = stack.stackId,
                                centerXPx = cx,
                                centerYPx = cy,
                                stacks = uiState.stacks,
                                canvasWidthPx = canvasWidthPx,
                                canvasHeightPx = canvasHeightPx
                            )
                        },
                        onDragEnded = { finalX, finalY ->
                            val target = mergeTargetId
                            draggingSourceId = null
                            mergeTargetId = null
                            viewModel.moveOrMergeStack(stack.stackId, finalX, finalY, target)
                        },
                        onTransformEnded = { scale, rot ->
                            viewModel.updateStackTransform(stack.stackId, scale, rot)
                        },
                        onPeelRemoveTop = { viewModel.peelRemoveSticker(stack.topCard) },
                        onCycleNext = { viewModel.cycleStackNext(stack.stackId) },
                        onCyclePrev = { viewModel.cycleStackPrev(stack.stackId) },
                        onUnstackTop = { viewModel.unstackTopCard(stack.stackId) },
                        onEditNote = { viewModel.openNoteEditor(it) },
                        onCycleWeather = { viewModel.cycleWeather(it) },
                        onCycleTrack = { viewModel.cycleTrack(it) },
                        onPickStickerPhoto = { id, uri -> viewModel.importStickerPhotoWithCutout(id, uri) },
                        onTogglePhotoCutout = { viewModel.togglePhotoCutoutMode(it) },
                        onVoiceSaved = { id, path, dur -> viewModel.saveVoiceRecording(id, path, dur) },
                        onRefreshResume = { viewModel.generateDailyResumeNow() },
                        onOpenSettings = viewModel::openSettingsSheet,
                        onOpenTutorial = viewModel::openTutorialAndConsumeSticker
                    )
                }

                if (uiState.stacks.isEmpty() && !uiState.isStudioMode) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(18.dp).size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.wall_empty_hint),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = viewModel::openDrawer,
                            shape = CircleShape,
                            modifier = Modifier.testTag("empty_open_drawer_button")
                        ) {
                            Text(stringResource(R.string.open_drawer_action))
                        }
                    }
                }
            }
        }

        // Swipe-up invisible drawer opener along bottom edge (always works cleanly!)
        if (!uiState.isStudioMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(if (uiState.isShortcutLaunch) 48.dp else 108.dp)
                    .pointerInput(Unit) {
                        var totalUp = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (totalUp < -36f) viewModel.openDrawer()
                                totalUp = 0f
                            },
                            onVerticalDrag = { _, dragAmount -> totalUp += dragAmount }
                        )
                    }
            )
        }

        // Top subtle badge when running in Live Blur Shortcut / Assistant mode
        if (isLiveBlurOverlay && !uiState.isStudioMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BlurOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.backdrop_live_mode_badge),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (onExitOverlay != null) {
                    Surface(
                        onClick = onExitOverlay,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
                        modifier = Modifier.testTag("exit_live_blur_button")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_sheet),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Simple upward chevron arrow + Floating Dock (HIDDEN when opened via shortcut!)
        AnimatedVisibility(
            visible = !uiState.isStudioMode && !uiState.isShortcutLaunch,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = if (isCompact) Modifier.align(Alignment.BottomCenter)
            else Modifier.align(Alignment.CenterStart)
        ) {
            if (isCompact) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Swipe up to open sticker drawer",
                        tint = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(onClick = viewModel::openDrawer)
                            .testTag("swipe_up_drawer_arrow")
                    )
                    FloatingWallDock(
                        isCompact = true,
                        isDrawerOpen = uiState.isDrawerOpen,
                        isBackdropOpen = uiState.isBackdropSheetOpen,
                        isStudioMode = uiState.isStudioMode,
                        isSettingsOpen = uiState.isSettingsSheetOpen,
                        onOpenDrawer = viewModel::openDrawer,
                        onOpenBackdrop = viewModel::openBackdropSheet,
                        onToggleStudio = viewModel::toggleStudioMode,
                        onReplayRipple = {
                            tapOverrideOrigin = null
                            viewModel.triggerRipple()
                        },
                        onOpenSettings = viewModel::openSettingsSheet
                    )
                }
            } else {
                FloatingWallDock(
                    isCompact = false,
                    isDrawerOpen = uiState.isDrawerOpen,
                    isBackdropOpen = uiState.isBackdropSheetOpen,
                    isStudioMode = uiState.isStudioMode,
                    isSettingsOpen = uiState.isSettingsSheetOpen,
                    onOpenDrawer = viewModel::openDrawer,
                    onOpenBackdrop = viewModel::openBackdropSheet,
                    onToggleStudio = viewModel::toggleStudioMode,
                    onReplayRipple = {
                        tapOverrideOrigin = null
                        viewModel.triggerRipple()
                    },
                    onOpenSettings = viewModel::openSettingsSheet
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.isStudioMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            RippleStudioOverlay(
                config = uiState.rippleConfig,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                onUpdateConfig = { newCfg, pulse -> viewModel.updateStudioRippleConfig(newCfg, pulse) },
                onPulsePreview = viewModel::triggerRipple,
                onReset = viewModel::resetStudioRippleConfig,
                onSaveAndClose = viewModel::saveAndCloseStudio
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (isCompact && !uiState.isStudioMode && !uiState.isShortcutLaunch) 104.dp else 18.dp,
                    start = 16.dp,
                    end = 16.dp
                )
        )
    }

    if (uiState.isDrawerOpen) {
        StickerDrawerSheet(
            appWidgetProviders = uiState.appWidgetProviders,
            installedApps = uiState.installedApps,
            isLoadingWidgets = uiState.isLoadingWidgets,
            widgetHostBridge = viewModel.widgetHostBridge,
            onDismiss = viewModel::closeDrawer,
            onAddBuiltinSticker = { viewModel.addBuiltinSticker(it) },
            onAddAppShortcutSticker = { viewModel.addAppShortcutSticker(it) },
            onRequestAppWidget = { item ->
                when (val step = viewModel.prepareAppWidget(item)) {
                    is WallViewModel.WidgetBindStep.LaunchBindIntent -> {
                        val intent = viewModel.widgetHostBridge.createBindIntent(step.appWidgetId, step.component)
                        runCatching { bindWidgetLauncher.launch(intent) }
                            .onFailure { viewModel.onWidgetBindResult(false) }
                    }
                    is WallViewModel.WidgetBindStep.LaunchConfigureIntent -> {
                        val info = viewModel.widgetHostBridge.getBoundProviderInfo(step.appWidgetId)
                        val intent = info?.let { viewModel.widgetHostBridge.createConfigureIntent(step.appWidgetId, it) }
                        if (intent != null) {
                            runCatching { configureWidgetLauncher.launch(intent) }
                                .onFailure { viewModel.onWidgetConfigureResult(false) }
                        } else {
                            viewModel.onWidgetConfigureResult(true)
                        }
                    }
                    WallViewModel.WidgetBindStep.BoundReady -> Unit
                    WallViewModel.WidgetBindStep.Failed -> Unit
                }
            }
        )
    }

    if (uiState.isBackdropSheetOpen) {
        BackdropSheet(
            config = uiState.backdropConfig,
            isLiveBlurOverlay = isLiveBlurOverlay,
            onDismiss = viewModel::closeBackdropSheet,
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSelectPreset = viewModel::selectBackdropPreset,
            onBlurRadiusChange = viewModel::updateBlurRadius,
            onLaunchLiveBlur = {
                viewModel.closeBackdropSheet()
                context.startActivity(Intent(context, BlurOverlayActivity::class.java))
            },
            onPinShortcut = {
                val shortcutIntent = Intent(context, BlurOverlayActivity::class.java).apply {
                    action = "com.aistudio.peelwall.rkvtzp.action.OPEN_LIVE_BLUR"
                }
                val shortcut = ShortcutInfoCompat.Builder(context, "pinned_live_blur")
                    .setShortLabel(context.getString(R.string.shortcut_blur_short))
                    .setLongLabel(context.getString(R.string.shortcut_blur_long))
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_blur))
                    .setIntent(shortcutIntent)
                    .build()
                if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                    ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
                }
                viewModel.closeBackdropSheet()
            }
        )
    }

    if (uiState.isSettingsSheetOpen) {
        SettingsSheet(
            aiConfig = uiState.aiConfig,
            isGeneratingResume = uiState.isGeneratingResume,
            rootStatus = uiState.rootStatus,
            onDismiss = viewModel::closeSettingsSheet,
            onSaveAiConfig = viewModel::saveAiConfig,
            onGenerateNow = viewModel::generateDailyResumeNow,
            onRunRootAction = viewModel::runRootAction,
            onShowToast = viewModel::showMessage
        )
    }

    if (uiState.isTutorialDialogOpen) {
        TutorialGuideDialog(
            onDismiss = viewModel::closeTutorialDialog,
            onCopied = { viewModel.showMessage("Guide copied to clipboard") }
        )
    }

    // Note Editing Dialog with one-tap Copy & Paste buttons so users never lose text!
    val editingId = uiState.editingNoteStickerId
    if (editingId != null) {
        val currentNote = uiState.stacks
            .flatMap { it.cards }
            .firstOrNull { it.id == editingId }
            ?.noteText.orEmpty()
        var draft by remember(editingId, currentNote) { mutableStateOf(currentNote) }
        val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

        AlertDialog(
            onDismissRequest = viewModel::closeNoteEditor,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.note_dialog_title))
                    Row {
                        IconButton(
                            onClick = {
                                clipboard.setPrimaryClip(ClipData.newPlainText("Note", draft))
                                viewModel.showMessage("Note copied")
                            },
                            modifier = Modifier.testTag("note_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy note")
                        }
                        IconButton(
                            onClick = {
                                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (pasted.isNotBlank()) {
                                    draft = (draft + (if (draft.isBlank()) "" else "\n") + pasted).take(160)
                                }
                            },
                            modifier = Modifier.testTag("note_paste_button")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste text")
                        }
                    }
                }
            },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 160) draft = it },
                    singleLine = false,
                    maxLines = 5,
                    placeholder = { Text("Write a note or paste https://...") },
                    modifier = Modifier.fillMaxWidth().testTag("note_edit_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveNoteText(editingId, draft) },
                    modifier = Modifier.testTag("note_save_button")
                ) {
                    Text(stringResource(R.string.note_dialog_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeNoteEditor) {
                    Text(stringResource(R.string.note_dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun BlurredBackdropLayer(
    config: BackdropConfig,
    modifier: Modifier = Modifier
) {
    val customBitmap: Bitmap? = remember(config.source, config.localImagePath) {
        if (config.source == BackdropSource.PHOTO_FILE) {
            BlurHelper.decodeFileSafely(config.localImagePath)
        } else null
    }
    val presetResId = when (config.preset) {
        WallPreset.AURORA -> R.drawable.img_wall_aurora
        WallPreset.SUNSET -> R.drawable.img_wall_sunset
        WallPreset.BOTANICAL -> R.drawable.img_wall_botanical
    }
    val blurModifier = if (config.blurRadiusDp > 0.5f) {
        Modifier.blur(radius = config.blurRadiusDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else Modifier

    Box(modifier = modifier) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_backdrop_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier)
            )
        } else {
            Image(
                painter = painterResource(id = presetResId),
                contentDescription = stringResource(R.string.cd_backdrop_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.30f)
                        )
                    )
                )
        )
    }
}

private fun findNearestMergeTarget(
    sourceStackId: String,
    centerXPx: Float,
    centerYPx: Float,
    stacks: List<com.aistudio.peelwall.rkvtzp.data.StickerStack>,
    canvasWidthPx: Float,
    canvasHeightPx: Float
): String? {
    val mergeRadiusPx = minOf(canvasWidthPx, canvasHeightPx) * 0.20f
    return stacks
        .asSequence()
        .filter { it.stackId != sourceStackId && it.cards.size < 5 }
        .map { candidate ->
            val dx = candidate.xFraction * canvasWidthPx - centerXPx
            val dy = candidate.yFraction * canvasHeightPx - centerYPx
            candidate.stackId to hypot(dx, dy)
        }
        .filter { it.second <= mergeRadiusPx }
        .minByOrNull { it.second }
        ?.first
}
