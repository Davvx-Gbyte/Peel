package com.aistudio.peelwall.rkvtzp.ui.shader

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import com.aistudio.peelwall.rkvtzp.data.RippleConfig
import kotlin.math.hypot

/**
 * Native AGSL RuntimeShader (Android 13+ / minSdk 33):
 *  - Radial shockwave refraction displacement (controlled by waveHeight & maxRadius)
 *  - RGB chromatic aberration separation across the wavefront
 *  - Luminous dual-tone Material You glow ring radiating from the saved origin
 */
private const val RIPPLE_AGSL_SOURCE = """
uniform shader content;
uniform float2 resolution;
uniform float2 origin;
uniform float progress;
uniform float maxRadius;
uniform float waveHeight;
uniform float chromatic;
uniform float glowIntensity;
layout(color) uniform half4 glowColorA;
layout(color) uniform half4 glowColorB;

half4 main(float2 fragCoord) {
    float2 delta = fragCoord - origin;
    float dist = length(delta);
    float2 dir = delta / max(dist, 0.001);

    // Ease-out front propagation so the burst feels explosive then silky
    float eased = 1.0 - pow(1.0 - clamp(progress, 0.0, 1.0), 2.35);
    float waveFront = eased * maxRadius;
    float bandWidth = max(46.0, maxRadius * 0.24);
    float envelope = exp(-pow((dist - waveFront) / bandWidth, 2.0));

    // Secondary softer trailing ring for organic liquid depth
    float trailingFront = max(0.0, waveFront - bandWidth * 1.15);
    float trailingEnv = exp(-pow((dist - trailingFront) / (bandWidth * 0.72), 2.0)) * 0.45;

    float fadeOut = smoothstep(1.0, 0.14, progress) * smoothstep(0.0, 0.05, progress);
    float wavePhase = (dist - waveFront) * (6.28318 / max(bandWidth * 1.45, 1.0));
    float displacementMag = (sin(wavePhase) * envelope + sin(wavePhase * 1.35) * trailingEnv) * waveHeight * fadeOut;

    float2 maxBound = max(resolution - float2(1.0, 1.0), float2(1.0, 1.0));
    float2 baseUv = clamp(fragCoord - dir * displacementMag, float2(0.0, 0.0), maxBound);

    // Chromatic aberration shifts red outward and blue inward across the wavefront crest
    float caOffset = chromatic * (envelope + trailingEnv) * fadeOut;
    float2 uvR = clamp(baseUv + dir * caOffset, float2(0.0, 0.0), maxBound);
    float2 uvG = baseUv;
    float2 uvB = clamp(baseUv - dir * caOffset, float2(0.0, 0.0), maxBound);

    half4 sampleR = content.eval(uvR);
    half4 sampleG = content.eval(uvG);
    half4 sampleB = content.eval(uvB);

    half3 rgb = half3(sampleR.r, sampleG.g, sampleB.b);
    half alpha = max(sampleG.a, max(sampleR.a, sampleB.a));

    // Dual-tone glowing crest + soft origin bloom on launch
    float originGlow = exp(-dist / max(maxRadius * 0.36, 1.0)) * smoothstep(0.68, 0.0, progress);
    float crest = smoothstep(0.18, 0.96, envelope) * fadeOut;
    float mixFactor = clamp(0.5 + 0.5 * sin(atan(delta.y, delta.x) * 2.0 + progress * 4.5), 0.0, 1.0);
    half3 tint = mix(glowColorA.rgb, glowColorB.rgb, half(mixFactor));

    float glowAmount = (crest * 0.58 + trailingEnv * fadeOut * 0.3 + originGlow * 0.52) * glowIntensity;
    half3 outRgb = rgb + tint * half(glowAmount);
    half outAlpha = clamp(alpha + half(glowAmount * 0.38), half(0.0), half(1.0));

    return half4(outRgb, outAlpha);
}
"""

@Composable
fun RippleShaderLayer(
    config: RippleConfig,
    progress: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glowPrimary = MaterialTheme.colorScheme.primary
    val glowTertiary = MaterialTheme.colorScheme.tertiary
    val isActive = progress in 0.002f..0.995f
    val shader = remember { RuntimeShader(RIPPLE_AGSL_SOURCE) }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = if (isActive && size.width > 1f && size.height > 1f) {
                        createAgslRippleEffect(
                            shader = shader,
                            width = size.width,
                            height = size.height,
                            config = config,
                            progress = progress,
                            colorA = glowPrimary,
                            colorB = glowTertiary
                        )
                    } else {
                        null
                    }
                }
        ) {
            content()
        }

        // Additive outer halo so launch glow blooms vibrantly even over translucent blur-behind windows
        if (isActive && config.glowIntensity > 0.01f) {
            RippleGlowHalo(
                config = config,
                progress = progress,
                primaryColor = glowPrimary,
                tertiaryColor = glowTertiary,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun createAgslRippleEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    config: RippleConfig,
    progress: Float,
    colorA: Color,
    colorB: Color
): androidx.compose.ui.graphics.RenderEffect {
    val diagonal = hypot(width, height)
    val maxRadiusPx = diagonal * config.radius
    val originX = config.originX * width
    val originY = config.originY * height

    shader.setFloatUniform("resolution", width, height)
    shader.setFloatUniform("origin", originX, originY)
    shader.setFloatUniform("progress", progress)
    shader.setFloatUniform("maxRadius", maxRadiusPx)
    shader.setFloatUniform("waveHeight", 4f + config.height * 46f)
    shader.setFloatUniform("chromatic", config.chromaticAberration * 22f)
    shader.setFloatUniform("glowIntensity", config.glowIntensity)
    shader.setColorUniform("glowColorA", colorA.toArgb())
    shader.setColorUniform("glowColorB", colorB.toArgb())

    return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}

@Composable
private fun RippleGlowHalo(
    config: RippleConfig,
    progress: Float,
    primaryColor: Color,
    tertiaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val diagonal = hypot(w, h)
        val maxR = diagonal * config.radius
        val eased = 1f - Math.pow((1f - progress.coerceIn(0f, 1f)).toDouble(), 2.35).toFloat()
        val front = eased * maxR
        val center = Offset(config.originX * w, config.originY * h)
        val fade = ((1f - progress) * 1.15f).coerceIn(0f, 1f) * (progress / 0.08f).coerceIn(0f, 1f)

        val bloomAlpha = (1f - (progress / 0.65f)).coerceIn(0f, 1f) * 0.45f * config.glowIntensity
        if (bloomAlpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = bloomAlpha),
                        tertiaryColor.copy(alpha = bloomAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (maxR * 0.42f).coerceAtLeast(16f)
                ),
                center = center,
                radius = (maxR * 0.42f).coerceAtLeast(16f),
                blendMode = BlendMode.Screen
            )
        }

        if (front > 4f) {
            val strokePx = (14f + config.height * 34f) * (0.4f + 0.6f * fade)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        primaryColor.copy(alpha = fade * 0.22f * config.glowIntensity),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (front + strokePx).coerceAtLeast(10f)
                ),
                center = center,
                radius = front + strokePx * 0.5f,
                blendMode = BlendMode.Screen
            )
        }
    }
}

/**
 * Computes the per-sticker shrink-and-bounce scale multiplier as the ripple wavefront
 * sweeps across a sticker's center point.
 */
fun computeRippleStickerScale(
    stickerXFraction: Float,
    stickerYFraction: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    config: RippleConfig,
    progress: Float
): Float {
    if (progress <= 0.001f || progress >= 0.998f || canvasWidthPx <= 1f || canvasHeightPx <= 1f) {
        return 1f
    }
    val dx = (stickerXFraction - config.originX) * canvasWidthPx
    val dy = (stickerYFraction - config.originY) * canvasHeightPx
    val dist = hypot(dx, dy)
    val diagonal = hypot(canvasWidthPx, canvasHeightPx)
    val maxR = diagonal * config.radius
    val eased = 1f - Math.pow((1f - progress.coerceIn(0f, 1f)).toDouble(), 2.35).toFloat()
    val waveFront = eased * maxR
    val band = (diagonal * 0.24f).coerceAtLeast(120f)

    val behindFront = (waveFront - dist) / band
    if (behindFront < -0.55f || behindFront > 2.6f) return 1f

    val dipEnvelope = when {
        behindFront < 0f -> {
            val t = (behindFront + 0.55f) / 0.55f
            -t * t
        }
        else -> {
            -kotlin.math.exp((-behindFront * 2.1f).toDouble()).toFloat() *
                kotlin.math.cos((behindFront * 4.4f).toDouble()).toFloat()
        }
    }
    val maxDip = 0.10f + config.height * 0.14f
    val fade = (1f - progress * 0.35f).coerceIn(0.6f, 1f)
    return (1f + dipEnvelope * maxDip * fade).coerceIn(0.72f, 1.14f)
}
