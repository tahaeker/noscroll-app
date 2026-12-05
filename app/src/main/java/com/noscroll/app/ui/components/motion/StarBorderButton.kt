package com.noscroll.app.ui.components.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion

/**
 * Birincil aksiyon (CTA) üzerinde kullanılan dönen ince ışık çerçeveli dokunsal buton.
 */
@Composable
fun StarBorderButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    filled: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val accent = accentColor ?: palette.accent

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = MotionTokens.calmSpring(),
        label = "starBtnScale",
    )

    val angle = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "starBorderTransition")
        val a by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "starAngle",
        )
        a
    } else {
        0f
    }

    val shape = RoundedCornerShape(16.dp)
    val bgColor = if (filled) accent else palette.surfaceHigh
    val fgColor = if (filled) palette.onAccent else palette.textPrimary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 52.dp)
            .clip(shape)
            .background(bgColor)
            .drawWithCache {
                val radiusPx = 16.dp.toPx()
                val strokePx = 1.5.dp.toPx()
                val sweep = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.68f to Color.Transparent,
                    0.86f to accent.copy(alpha = 0.85f),
                    0.96f to Color.White.copy(alpha = if (palette.isDark) 0.65f else 0.85f),
                    1.0f to Color.Transparent,
                )
                onDrawWithContent {
                    drawContent()
                    // Alt taban 1dp kenarlık
                    drawRoundRect(
                        color = if (filled) accent else palette.hairlineBorder,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    if (!reducedMotion && !filled) {
                        rotate(degrees = angle) {
                            drawRoundRect(
                                brush = sweep,
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = Stroke(width = strokePx),
                            )
                        }
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = fgColor,
            )
        }
    }
}
