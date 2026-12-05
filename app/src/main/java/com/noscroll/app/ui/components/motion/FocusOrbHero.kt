package com.noscroll.app.ui.components.motion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ProtectionVisualState {
    ACTIVE,
    PAUSED,
    INACTIVE,
}

// Sakin odak küresi AGSL RuntimeShader kaynağı (API 33+)
private const val FOCUS_ORB_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 uPrimaryColor;
uniform float4 uSecondaryColor;
uniform float uIntensity;

half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - 0.5 * uResolution) / min(uResolution.x, uResolution.y);
    float dist = length(uv);
    float angle = atan(uv.y, uv.x);

    float wave1 = sin(angle * 3.0 + uTime * 1.15) * 0.032 * uIntensity;
    float wave2 = cos(angle * 2.0 - uTime * 0.85) * 0.024 * uIntensity;
    float radius = 0.36 + wave1 + wave2;

    float coreGlow = exp(-pow(dist / max(radius, 0.001), 2.2)) * 0.56;
    float rim = exp(-pow((dist - radius) * 14.0, 2.0)) * 0.38;
    float outerHalo = exp(-pow(dist / 0.44, 2.8)) * 0.16;

    // Kenarlara ulaşmadan sıfıra pürüzsüz sönümle (kare kesilme izini tamamen yok eder)
    float edgeFade = smoothstep(0.49, 0.30, dist);
    float blend = 0.5 + 0.5 * sin(angle + uTime * 0.7);
    float3 col = mix(uPrimaryColor.rgb, uSecondaryColor.rgb, blend);
    float alpha = clamp((coreGlow + rim + outerHalo) * edgeFade * uPrimaryColor.a, 0.0, 1.0);
    return half4(col * alpha, alpha);
}
"""

/**
 * Ana ekranın odak küresi etkileşim bileşeni.
 * - Android 13+ (API 33+): GPU AGSL RuntimeShader ile organik nefes alan odak küresi.
 * - API 24–32 ve Reduced Motion: Sıfır allocation Canvas radialGradient fallback.
 * - Pil koruması: ON_PAUSE yaşam döngüsünde animasyon saati durur.
 */
@Composable
fun FocusOrbHero(
    state: ProtectionVisualState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 172.dp,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isResumed = true
            if (event == Lifecycle.Event.ON_PAUSE) isResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val targetPrimary = when (state) {
        ProtectionVisualState.ACTIVE -> palette.accent
        ProtectionVisualState.PAUSED -> palette.warning
        ProtectionVisualState.INACTIVE -> palette.danger
    }
    val targetSecondary = when (state) {
        ProtectionVisualState.ACTIVE -> Color(0xFF0EA5A4)
        ProtectionVisualState.PAUSED -> Color(0xFFF59E0B)
        ProtectionVisualState.INACTIVE -> Color(0xFF64748B)
    }

    val primaryColor by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(MotionTokens.STATE_MS),
        label = "orbPrimary",
    )
    val secondaryColor by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(MotionTokens.STATE_MS),
        label = "orbSecondary",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = MotionTokens.tactileSpring(),
        label = "orbMagnetScale",
    )

    val animateContinuously = !reducedMotion && isResumed && state != ProtectionVisualState.INACTIVE
    val phase: Float = if (animateContinuously) {
        val infinite = rememberInfiniteTransition(label = "focusOrbPhase")
        val animated by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbTime",
        )
        animated
    } else {
        0f
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(FOCUS_ORB_AGSL)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    val semanticLabel = when (state) {
        ProtectionVisualState.ACTIVE -> "Koruma aktif odak küresi. Mola için dokun"
        ProtectionVisualState.PAUSED -> "Koruma 15 dakika molada. Devam ettirmek için dokun"
        ProtectionVisualState.INACTIVE -> "Koruma kapalı. Erişilebilirlik ayarını açmak için dokun"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics { contentDescription = semanticLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val minDim = minOf(w, h)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null && !reducedMotion) {
                runtimeShader.setFloatUniform("uResolution", w, h)
                runtimeShader.setFloatUniform("uTime", phase)
                runtimeShader.setFloatUniform(
                    "uPrimaryColor",
                    primaryColor.red,
                    primaryColor.green,
                    primaryColor.blue,
                    if (palette.isDark) 0.92f else 0.72f,
                )
                runtimeShader.setFloatUniform(
                    "uSecondaryColor",
                    secondaryColor.red,
                    secondaryColor.green,
                    secondaryColor.blue,
                    0.85f,
                )
                val intensity = when (state) {
                    ProtectionVisualState.ACTIVE -> 1.0f
                    ProtectionVisualState.PAUSED -> 0.55f
                    ProtectionVisualState.INACTIVE -> 0.25f
                }
                runtimeShader.setFloatUniform("uIntensity", intensity)
                drawCircle(
                    brush = ShaderBrush(runtimeShader),
                    radius = minDim * 0.5f,
                    center = center,
                )
            } else {
                // API 24-32 ve Reduced Motion için yumuşak Canvas fallback
                val breath = if (animateContinuously) 0.95f + 0.05f * sin(phase) else 1f
                val drift = Offset(
                    x = center.x + if (animateContinuously) cos(phase) * minDim * 0.03f else 0f,
                    y = center.y + if (animateContinuously) sin(phase) * minDim * 0.03f else 0f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (palette.isDark) 0.36f else 0.24f),
                            secondaryColor.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                        center = drift,
                        radius = minDim * 0.49f * breath,
                    ),
                    radius = minDim * 0.49f,
                    center = center,
                )
            }

            // İnce dış odak halkası
            drawCircle(
                color = primaryColor.copy(alpha = if (state == ProtectionVisualState.ACTIVE) 0.35f else 0.22f),
                radius = minDim * 0.355f,
                center = center,
                style = Stroke(width = 1.25.dp.toPx()),
            )

            // İç mat kapsül
            drawCircle(
                color = palette.surface.copy(alpha = if (palette.isDark) 0.88f else 0.94f),
                radius = minDim * 0.265f,
                center = center,
            )
            drawCircle(
                color = palette.hairlineBorder,
                radius = minDim * 0.265f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Merkezde NoScroll geometrik kesintili akış marka işareti
            val markSize = minDim * 0.22f
            val left = center.x - markSize * 0.36f
            val right = center.x + markSize * 0.36f
            val top = center.y - markSize * 0.56f
            val bottom = center.y + markSize * 0.56f
            val strokePx = 2.6.dp.toPx()

            // Dikey akış çerçevesi (kesilmiş üst/alt yaylar)
            drawRoundRect(
                color = palette.textPrimary.copy(alpha = 0.9f),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                cornerRadius = CornerRadius(markSize * 0.24f, markSize * 0.24f),
                style = Stroke(width = strokePx),
            )
            // Orta şerit boşluğu (dikey akışı kesen kanal)
            drawRect(
                color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.98f),
                topLeft = Offset(left - strokePx, center.y - markSize * 0.22f),
                size = Size((right - left) + strokePx * 2f, markSize * 0.44f),
            )
            // Yatay durdurma kesiti
            val cutOuter = markSize * 0.62f
            val cutInner = markSize * 0.21f
            drawLine(
                color = primaryColor,
                start = Offset(center.x - cutOuter, center.y),
                end = Offset(center.x - cutInner, center.y),
                strokeWidth = strokePx * 1.15f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = primaryColor,
                start = Offset(center.x + cutInner, center.y),
                end = Offset(center.x + cutOuter, center.y),
                strokeWidth = strokePx * 1.15f,
                cap = StrokeCap.Round,
            )
            // Merkez odak çekirdeği
            drawCircle(
                color = primaryColor,
                radius = markSize * 0.11f,
                center = center,
            )
        }
    }
}
