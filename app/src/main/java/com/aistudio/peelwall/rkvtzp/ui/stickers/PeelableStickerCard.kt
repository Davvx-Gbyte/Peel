package com.aistudio.peelwall.rkvtzp.ui.stickers

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.BuiltinWidgetType
import com.aistudio.peelwall.rkvtzp.data.StickerKind
import com.aistudio.peelwall.rkvtzp.data.StickerStack
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.ui.theme.StickerBorderWhite
import com.aistudio.peelwall.rkvtzp.ui.theme.StickerUndersideLight
import com.aistudio.peelwall.rkvtzp.ui.theme.StickerUndersideTint
import com.aistudio.peelwall.rkvtzp.widgets.WidgetHostBridge
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private class UnifiedPeeledShape(
    private val cornerRadiusPx: Float,
    private val cutPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val r = cornerRadiusPx.coerceAtMost(minOf(w, h) * 0.28f)
        val maxCut = (minOf(w, h) * 0.72f).coerceAtLeast(0f)
        val cut = cutPx.coerceIn(0f, maxCut)

        val path = Path().apply {
            moveTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            if (cut <= 0.5f) {
                lineTo(w, h - r)
                quadraticTo(w, h, w - r, h)
            } else {
                val rightY = (h - cut).coerceAtLeast(r)
                val bottomX = (w - cut).coerceAtLeast(r)
                lineTo(w, rightY)
                lineTo(bottomX, h)
            }
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun PeelableStickerStackView(
    stack: StickerStack,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    rippleScaleMultiplier: Float,
    isMergeTarget: Boolean,
    isStudioMode: Boolean,
    aiConfig: AiConfig,
    isGeneratingResume: Boolean,
    isSegmentingPhoto: Boolean,
    widgetHostBridge: WidgetHostBridge,
    onBringToFront: () -> Unit,
    onDragMoved: (centerXPx: Float, centerYPx: Float) -> Unit,
    onDragEnded: (finalXFraction: Float, finalYFraction: Float) -> Unit,
    onTransformEnded: (scale: Float, rotationDeg: Float) -> Unit,
    onPeelRemoveTop: () -> Unit,
    onCycleNext: () -> Unit,
    onCyclePrev: () -> Unit,
    onUnstackTop: () -> Unit,
    onEditNote: (String) -> Unit,
    onCycleWeather: (String) -> Unit,
    onCycleTrack: (String) -> Unit,
    onPickStickerPhoto: (String, Uri) -> Unit,
    onTogglePhotoCutout: (String) -> Unit,
    onVoiceSaved: (String, String?, Long) -> Unit,
    onRefreshResume: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val topCard = stack.topCard
    val isTutorialSticker = topCard.stickerKind == StickerKind.BUILTIN &&
        topCard.widgetType == BuiltinWidgetType.TUTORIAL
    val isAppWidget = topCard.stickerKind == StickerKind.APP_WIDGET
    val isCdOrDisc = topCard.stickerKind == StickerKind.BUILTIN &&
        topCard.widgetType == BuiltinWidgetType.CD

    val matchedCornerDp = remember(isAppWidget, isCdOrDisc) {
        when {
            isAppWidget -> widgetHostBridge.systemWidgetCornerRadiusDp()
            isCdOrDisc -> 26f
            else -> 22f
        }
    }

    val widthDp = topCard.widthDp.dp
    val heightDp = topCard.heightDp.dp
    val widthPx = with(density) { widthDp.toPx() }
    val heightPx = with(density) { heightDp.toPx() }
    val baseMinPx = minOf(widthPx, heightPx)

    // Entry slap-down animation ("peel and place")
    val entryProgress = remember(topCard.id) { Animatable(0f) }
    LaunchedEffect(topCard.id) {
        entryProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    // Subtle breathing pre-peeled corner affordance — zero text!
    val breathe = rememberInfiniteTransition(label = "peel_breathe")
    val idleCurlFraction by breathe.animateFloat(
        initialValue = 0.21f,
        targetValue = 0.255f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "peel_idle"
    )

    // Interactive single-finger drag + two-finger pinch resize & rotate state
    var dragOffsetX by remember(stack.stackId) { mutableFloatStateOf(0f) }
    var dragOffsetY by remember(stack.stackId) { mutableFloatStateOf(0f) }
    var liveScale by remember(stack.stackId, topCard.scale) { mutableFloatStateOf(topCard.scale) }
    var liveRotation by remember(stack.stackId, topCard.rotationDeg) { mutableFloatStateOf(topCard.rotationDeg) }
    var isDraggingBody by remember { mutableStateOf(false) }

    // Interactive corner peel & clean lift-off dismissal animation
    val peelAnim = remember(topCard.id) { Animatable(0f) }
    val dismissAnim = remember(topCard.id) { Animatable(0f) }
    var isPeeling by remember { mutableStateOf(false) }
    var hasCrossedThreshold by remember { mutableStateOf(false) }
    var isPeelDismissed by remember { mutableStateOf(false) }

    val activeCurlFraction = when {
        isTutorialSticker -> 0f
        isPeeling || peelAnim.value > 0.01f -> peelAnim.value.coerceIn(0.18f, 0.64f)
        else -> idleCurlFraction
    }

    val dragScale by animateFloatAsState(
        targetValue = when {
            isDraggingBody -> 1.05f
            isMergeTarget -> 1.08f
            else -> 1f
        },
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "sticker_drag_scale"
    )

    val dismissProgress = dismissAnim.value
    val entryScale = 1.24f - 0.24f * entryProgress.value
    val entryLiftRotation = (1f - entryProgress.value) * -10f
    val combinedScale = liveScale * entryScale * dragScale * rippleScaleMultiplier * (1f - dismissProgress * 0.14f)

    val dismissDriftX = -dismissProgress * widthPx * 0.28f
    val dismissDriftY = -dismissProgress * heightPx * 0.42f

    val centerXPx = stack.xFraction * canvasWidthPx + dragOffsetX + dismissDriftX
    val centerYPx = stack.yFraction * canvasHeightPx + dragOffsetY + dismissDriftY
    val topLeftX = (centerXPx - widthPx / 2f).roundToInt()
    val topLeftY = (centerYPx - heightPx / 2f).roundToInt()

    val peelThreshold = 0.45f
    val cornerRadiusPx = with(density) { matchedCornerDp.dp.toPx() }
    val borderPx = with(density) { 6.dp.toPx() }
    val peelCutPx = if (isTutorialSticker) {
        0f
    } else {
        (baseMinPx * activeCurlFraction).coerceIn(
            with(density) { 24.dp.toPx() },
            (baseMinPx * 0.68f).coerceAtLeast(with(density) { 28.dp.toPx() })
        )
    }

    val dynamicElevationDp = when {
        isPeelDismissed -> 24.dp
        isTutorialSticker -> 20.dp
        isDraggingBody -> 22.dp
        isPeeling -> 16.dp
        else -> (8 + (1f - entryProgress.value) * 14f).dp
    }

    Box(
        modifier = modifier
            .offset { IntOffset(topLeftX, topLeftY) }
            .zIndex(if (isDraggingBody || isPeeling || isPeelDismissed || isTutorialSticker) 999f else stack.zIndex.toFloat())
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
                rotationZ = liveRotation + entryLiftRotation +
                    (-dismissProgress * 16f) +
                    (if (isDraggingBody) (dragOffsetX * 0.012f).coerceIn(-5f, 5f) else 0f)
                alpha = if (isPeelDismissed) (1f - dismissProgress).coerceIn(0f, 1f)
                else entryProgress.value.coerceIn(0f, 1f)
            }
            .testTag("sticker_stack_${stack.stackId}")
    ) {
        // Luminous animated halo for the first-launch glowing TUTORIAL sticker
        if (isTutorialSticker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = (-8).dp, y = (-8).dp)
                    .size(width = widthDp + 16.dp, height = heightDp + 16.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF00E5FF).copy(alpha = 0.55f),
                                Color(0xFFAA00FF).copy(alpha = 0.30f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(32.dp)
                    )
            )
        }

        // Magnetic stack-merge glow ring when another sticker hovers close
        if (isMergeTarget) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = (-6).dp, y = (-6).dp)
                    .size(width = widthDp + 12.dp, height = heightDp + 12.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        shape = RoundedCornerShape((matchedCornerDp + 6f).dp)
                    )
            )
        }

        // Peeking vinyl deck layers behind the active top card when stacked
        if (stack.isStacked) {
            val backCount = (stack.cards.size - 1).coerceAtMost(3)
            for (depth in backCount downTo 1) {
                val peekOffset = (depth * 7).dp
                val peekRot = if (depth % 2 == 1) 5.5f else -5.2f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = peekOffset, y = (depth * 5).dp)
                        .graphicsLayer { rotationZ = peekRot }
                        .shadow(4.dp, RoundedCornerShape(matchedCornerDp.dp))
                        .background(StickerBorderWhite.copy(alpha = 0.92f), RoundedCornerShape(matchedCornerDp.dp))
                        .padding(5.dp)
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(
                                alpha = (0.72f - depth * 0.14f).coerceAtLeast(0.30f)
                            ),
                            shape = RoundedCornerShape((matchedCornerDp - 5f).coerceAtLeast(8f).dp)
                        )
                )
            }
        }

        val unifiedShape = remember(cornerRadiusPx, peelCutPx) {
            UnifiedPeeledShape(cornerRadiusPx, peelCutPx)
        }
        val innerCornerDp = (matchedCornerDp - 6f).coerceAtLeast(8f).dp

        // Unified multi-touch gesture handler: single-finger drag OR two-finger pinch-resize & rotate!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isStudioMode && !isPeelDismissed) {
                        Modifier.pointerInput(stack.stackId, canvasWidthPx, canvasHeightPx) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var didTransform = false
                                var didMove = false
                                var totalPanX = 0f
                                var totalPanY = 0f
                                var startedFront = false

                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) break

                                    val zoom = event.calculateZoom()
                                    val rotation = event.calculateRotation()
                                    val pan = event.calculatePan()

                                    if (pressedCount >= 2) {
                                        if (!startedFront) {
                                            startedFront = true
                                            isDraggingBody = true
                                            onBringToFront()
                                        }
                                        if (abs(zoom - 1f) > 0.004f || abs(rotation) > 0.15f) {
                                            didTransform = true
                                            liveScale = (liveScale * zoom).coerceIn(0.60f, 2.0f)
                                            liveRotation += rotation
                                        }
                                        dragOffsetX += pan.x
                                        dragOffsetY += pan.y
                                        event.changes.forEach { it.consume() }
                                    } else if (pressedCount == 1) {
                                        totalPanX += pan.x
                                        totalPanY += pan.y
                                        val movedDist = kotlin.math.hypot(totalPanX, totalPanY)
                                        if (movedDist > viewConfiguration.touchSlop) {
                                            if (!didMove) {
                                                didMove = true
                                                isDraggingBody = true
                                                startedFront = true
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onBringToFront()
                                            }
                                            dragOffsetX += pan.x
                                            dragOffsetY += pan.y
                                            event.changes.forEach { it.consume() }
                                            onDragMoved(
                                                stack.xFraction * canvasWidthPx + dragOffsetX,
                                                stack.yFraction * canvasHeightPx + dragOffsetY
                                            )
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                isDraggingBody = false
                                if (didTransform) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTransformEnded(liveScale, liveRotation)
                                }
                                if (didMove || (didTransform && (abs(dragOffsetX) > 6f || abs(dragOffsetY) > 6f))) {
                                    val finalX = (stack.xFraction * canvasWidthPx + dragOffsetX) /
                                        canvasWidthPx.coerceAtLeast(1f)
                                    val finalY = (stack.yFraction * canvasHeightPx + dragOffsetY) /
                                        canvasHeightPx.coerceAtLeast(1f)
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDragEnded(finalX, finalY)
                                } else {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // Card body clipped once with unifiedShape matching Android system widget radius!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = dynamicElevationDp,
                        shape = unifiedShape,
                        clip = false,
                        ambientColor = if (isTutorialSticker) Color(0xFF00E5FF) else Color.Black.copy(alpha = 0.45f),
                        spotColor = if (isTutorialSticker) Color(0xFFAA00FF) else Color.Black.copy(alpha = 0.48f)
                    )
                    .clip(unifiedShape)
                    .background(StickerBorderWhite)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(innerCornerDp))
                ) {
                    when (topCard.stickerKind) {
                        StickerKind.APP_WIDGET -> AppWidgetStickerContent(
                            record = topCard,
                            widgetHostBridge = widgetHostBridge
                        )
                        StickerKind.APP_SHORTCUT -> AppShortcutStickerContent(
                            record = topCard,
                            widgetHostBridge = widgetHostBridge
                        )
                        StickerKind.BUILTIN -> BuiltinStickerContent(
                            record = topCard,
                            aiConfig = aiConfig,
                            isGeneratingResume = isGeneratingResume,
                            isSegmentingPhoto = isSegmentingPhoto,
                            onEditNote = { onEditNote(topCard.id) },
                            onCycleWeather = { onCycleWeather(topCard.id) },
                            onCycleTrack = { onCycleTrack(topCard.id) },
                            onPickStickerPhoto = onPickStickerPhoto,
                            onTogglePhotoCutout = onTogglePhotoCutout,
                            onVoiceSaved = onVoiceSaved,
                            onRefreshResume = onRefreshResume,
                            onOpenSettings = onOpenSettings,
                            onOpenTutorial = onOpenTutorial
                        )
                    }

                    // Glossy vinyl sheen along top-left diagonal
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color.Transparent,
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(widthPx * 0.65f, heightPx * 0.6f)
                                )
                            )
                    )
                }
            }

            // Geometrically exact curled underside flap (omitted on Tutorial badge)
            if (!isTutorialSticker) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val r = cornerRadiusPx.coerceAtMost(minOf(w, h) * 0.28f)
                    val maxCut = (minOf(w, h) * 0.72f).coerceAtLeast(0f)
                    val cut = peelCutPx.coerceIn(0f, maxCut)
                    if (cut > 8f) {
                        val pTop = Offset(w, (h - cut).coerceAtLeast(r))
                        val pBottom = Offset((w - cut).coerceAtLeast(r), h)
                        val foldMid = Offset((pTop.x + pBottom.x) * 0.5f, (pTop.y + pBottom.y) * 0.5f)
                        val flapTip = Offset(
                            (2f * foldMid.x - w).coerceAtLeast(borderPx),
                            (2f * foldMid.y - h).coerceAtLeast(borderPx)
                        )

                        val shadowPath = Path().apply {
                            moveTo(pTop.x, pTop.y)
                            lineTo(flapTip.x - cut * 0.12f, flapTip.y - cut * 0.08f)
                            lineTo(pBottom.x, pBottom.y)
                            close()
                        }
                        drawPath(
                            path = shadowPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                center = flapTip,
                                radius = (cut * 1.1f).coerceAtLeast(16f)
                            )
                        )

                        val flapPath = Path().apply {
                            moveTo(pTop.x, pTop.y)
                            quadraticTo(
                                (pTop.x + flapTip.x) * 0.5f - cut * 0.04f,
                                (pTop.y + flapTip.y) * 0.5f - cut * 0.04f,
                                flapTip.x,
                                flapTip.y
                            )
                            quadraticTo(
                                (pBottom.x + flapTip.x) * 0.5f - cut * 0.04f,
                                (pBottom.y + flapTip.y) * 0.5f - cut * 0.04f,
                                pBottom.x,
                                pBottom.y
                            )
                            close()
                        }
                        val flapMidColor = if (hasCrossedThreshold && isPeeling) {
                            Color(0xFFFFD8D1)
                        } else {
                            StickerUndersideLight
                        }
                        val flapCreaseColor = if (hasCrossedThreshold && isPeeling) {
                            Color(0xFFFF8F7A)
                        } else {
                            StickerUndersideTint
                        }
                        drawPath(
                            path = flapPath,
                            brush = Brush.linearGradient(
                                colors = listOf(Color.White, flapMidColor, flapCreaseColor),
                                start = flapTip,
                                end = foldMid
                            )
                        )
                        drawPath(
                            path = flapPath,
                            color = Color.White.copy(alpha = 0.90f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }

            // Stack indicator dots + horizontal flick zone + unstack pill when stacked
            if (stack.isStacked && !isStudioMode && !isPeelDismissed) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .pointerInput(stack.stackId) {
                            var accumulated = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (accumulated < -28f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCycleNext()
                                    } else if (accumulated > 28f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCyclePrev()
                                    }
                                    accumulated = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulated += dragAmount
                                }
                            )
                        }
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleNext()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("stack_dots_${stack.stackId}"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    stack.cards.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (idx == 0) 14.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 0) Color.White else Color.White.copy(alpha = 0.45f)
                                )
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUnstackTop()
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.46f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 4.dp, start = 4.dp)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .testTag("unstack_btn_${stack.stackId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LayersClear,
                            contentDescription = stringResource(R.string.cd_widget_unstack),
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Generous 56dp corner peel grab target (omitted on Tutorial badge)
            if (!isStudioMode && !isPeelDismissed && !isTutorialSticker) {
                val peelDesc = stringResource(R.string.cd_peel_corner)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(56.dp)
                        .semantics { contentDescription = peelDesc }
                        .pointerInput(topCard.id) {
                            var pulled = idleCurlFraction
                            detectDragGestures(
                                onDragStart = {
                                    isPeeling = true
                                    hasCrossedThreshold = false
                                    pulled = idleCurlFraction
                                    onBringToFront()
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragEnd = {
                                    val remove = peelAnim.value >= peelThreshold
                                    if (remove) {
                                        isPeelDismissed = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            dismissAnim.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(
                                                    durationMillis = 260,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                            onPeelRemoveTop()
                                        }
                                    } else {
                                        scope.launch {
                                            peelAnim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                            isPeeling = false
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        peelAnim.animateTo(0f, spring())
                                        isPeeling = false
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val inwardDelta = (-dragAmount.x - dragAmount.y) / (baseMinPx * 1.15f).coerceAtLeast(1f)
                                    pulled = (pulled + inwardDelta).coerceIn(0.18f, 0.64f)
                                    val crossed = pulled >= peelThreshold
                                    if (crossed && !hasCrossedThreshold) {
                                        hasCrossedThreshold = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (!crossed && hasCrossedThreshold) {
                                        hasCrossedThreshold = false
                                    }
                                    scope.launch { peelAnim.snapTo(pulled) }
                                }
                            )
                        }
                        .testTag("peel_corner_${topCard.id}")
                )
            }
        }
    }
}
