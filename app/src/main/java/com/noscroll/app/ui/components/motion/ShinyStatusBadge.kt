package com.noscroll.app.ui.components.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * İnce parlama efektli durum rozeti.
 */
@Composable
fun ShinyStatusBadge(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    shimmer: Boolean = true,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()

    val offset = if (shimmer && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "shinyBadge")
        val anim by infinite.animateFloat(
            initialValue = -120f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shinyOffset",
        )
        anim
    } else {
        -1f
    }

    val textStyle = if (shimmer && !reducedMotion) {
        MaterialTheme.typography.labelMedium.copy(
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.textSecondary,
                    palette.textPrimary,
                    palette.textSecondary,
                ),
                start = Offset(offset, 0f),
                end = Offset(offset + 120f, 0f),
            ),
        )
    } else {
        MaterialTheme.typography.labelMedium.copy(color = palette.textSecondary)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairlineBorder),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = textStyle,
            )
        }
    }
}

/**
 * Tek seferlik 10-ışınlı vektör kıvılcım geri bildirim katmanı.
 */
@Composable
fun ClickSparkBox(
    sparkTrigger: Int,
    sparkColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(1f) }

    LaunchedEffect(sparkTrigger) {
        if (sparkTrigger > 0 && !reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(MotionTokens.SPARK_MS))
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        content()
        if (progress.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val p = progress.value
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = minOf(size.width, size.height) * 0.52f
                val innerR = maxR * (0.35f + p * 0.55f)
                val outerR = maxR * (0.48f + p * 0.52f)
                val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f
                val rays = 10

                for (i in 0 until rays) {
                    val theta = (2.0 * PI * i / rays).toFloat()
                    val sx = cx + cos(theta) * innerR
                    val sy = cy + sin(theta) * innerR
                    val ex = cx + cos(theta) * outerR
                    val ey = cy + sin(theta) * outerR
                    drawLine(
                        color = sparkColor.copy(alpha = alpha),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 2.dp.toPx() * (1f - p * 0.4f),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
