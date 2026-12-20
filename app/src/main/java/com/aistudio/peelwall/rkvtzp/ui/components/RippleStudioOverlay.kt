package com.aistudio.peelwall.rkvtzp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.RippleConfig
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun RippleStudioOverlay(
    config: RippleConfig,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onUpdateConfig: (RippleConfig, Boolean) -> Unit,
    onPulsePreview: () -> Unit,
    onReset: () -> Unit,
    onSaveAndClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.16f))
    ) {
        // Full-canvas gesture target: drag inside ring moves origin, drag near dashed halo scales size!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(config, canvasWidthPx, canvasHeightPx) {
                    var dragModeIsRadius = false
                    var latestConfig = config
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val w = canvasWidthPx.coerceAtLeast(1f)
                            val h = canvasHeightPx.coerceAtLeast(1f)
                            val ox = latestConfig.originX * w
                            val oy = latestConfig.originY * h
                            val previewRadius = (minOf(w, h) * 0.34f * latestConfig.radius).coerceAtLeast(70f)
                            val distFromOrigin = hypot(startOffset.x - ox, startOffset.y - oy)
                            dragModeIsRadius = abs(distFromOrigin - previewRadius) < 42f
                        },
                        onDragEnd = {
                            onUpdateConfig(latestConfig, true)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val w = canvasWidthPx.coerceAtLeast(1f)
                            val h = canvasHeightPx.coerceAtLeast(1f)
                            val pos = change.position
                            latestConfig = if (dragModeIsRadius) {
                                val ox = latestConfig.originX * w
                                val oy = latestConfig.originY * h
                                val d = hypot(pos.x - ox, pos.y - oy)
                                val newRadius = (d / (minOf(w, h) * 0.34f).coerceAtLeast(1f)).coerceIn(0.35f, 1.35f)
                                latestConfig.copy(radius = newRadius)
                            } else {
                                latestConfig.copy(
                                    originX = (pos.x / w).coerceIn(0.06f, 0.94f),
                                    originY = (pos.y / h).coerceIn(0.08f, 0.72f)
                                )
                            }
                            onUpdateConfig(latestConfig, false)
                        }
                    )
                }
                .testTag("ripple_studio_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ox = config.originX * size.width
                val oy = config.originY * size.height
                val origin = Offset(ox, oy)
                val previewRadius = (minOf(size.width, size.height) * 0.34f * config.radius).coerceAtLeast(60f)

                // Soft glowing origin halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.34f * config.glowIntensity.coerceAtLeast(0.2f)),
                            tertiary.copy(alpha = 0.14f * config.glowIntensity.coerceAtLeast(0.2f)),
                            Color.Transparent
                        ),
                        center = origin,
                        radius = previewRadius
                    ),
                    center = origin,
                    radius = previewRadius
                )

                // Dashed outer ripple size handle ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    center = origin,
                    radius = previewRadius,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )

                // Center origin dot & crosshair
                drawCircle(color = primary, radius = 16.dp.toPx(), center = origin)
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = origin)
                drawCircle(
                    color = Color.White.copy(alpha = 0.6f),
                    radius = 28.dp.toPx(),
                    center = origin,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Top badge showing active shader backend
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.studio_shader_agsl),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Bottom floating studio control HUD
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            tonalElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    text = stringResource(R.string.studio_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.studio_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                StudioSliderRow(
                    label = stringResource(R.string.studio_size),
                    value = config.radius,
                    range = 0.35f..1.35f,
                    valueLabel = "${((config.radius) * 100).toInt()}%",
                    tag = "studio_slider_size",
                    onChange = { onUpdateConfig(config.copy(radius = it), false) },
                    onFinish = onPulsePreview
                )
                StudioSliderRow(
                    label = stringResource(R.string.studio_height),
                    value = config.height,
                    range = 0.15f..1.0f,
                    valueLabel = "${(config.height * 100).toInt()}%",
                    tag = "studio_slider_height",
                    onChange = { onUpdateConfig(config.copy(height = it), false) },
                    onFinish = onPulsePreview
                )
                StudioSliderRow(
                    label = stringResource(R.string.studio_chromatic),
                    value = config.chromaticAberration,
                    range = 0.0f..1.0f,
                    valueLabel = "${(config.chromaticAberration * 100).toInt()}%",
                    tag = "studio_slider_chromatic",
                    onChange = { onUpdateConfig(config.copy(chromaticAberration = it), false) },
                    onFinish = onPulsePreview
                )
                StudioSliderRow(
                    label = stringResource(R.string.studio_glow),
                    value = config.glowIntensity,
                    range = 0.0f..1.0f,
                    valueLabel = "${(config.glowIntensity * 100).toInt()}%",
                    tag = "studio_slider_glow",
                    onChange = { onUpdateConfig(config.copy(glowIntensity = it), false) },
                    onFinish = onPulsePreview
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("studio_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_ripple),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    FilledTonalButton(
                        onClick = onPulsePreview,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_pulse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Waves,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_test_wave))
                    }
                    Button(
                        onClick = onSaveAndClose,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_save_ripple),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    tag: String,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(96.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinish,
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .testTag(tag)
        )
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(38.dp)
        )
    }
}
