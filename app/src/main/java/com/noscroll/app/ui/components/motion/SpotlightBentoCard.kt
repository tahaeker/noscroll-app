package com.noscroll.app.ui.components.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion

/**
 * Düz 1dp hairline kenarlıklı, dokunma odaklı radyal ışık tepkili Bento kartı.
 * Ağır gölge yerine dokunma noktasında yumuşak radyal ışık tepkisi verir.
 */
@Composable
fun SpotlightBentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    spotlightColor: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()
    val shape = RoundedCornerShape(cornerRadius)

    var touchPoint by remember { mutableStateOf(Offset.Unspecified) }
    var isTouching by remember { mutableStateOf(false) }

    val glowAlpha by animateFloatAsState(
        targetValue = if (isTouching && !reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = if (isTouching) MotionTokens.MICRO_MS else MotionTokens.STATE_MS),
        label = "spotlightAlpha",
    )

    val glowTint = spotlightColor ?: palette.spotlight

    Surface(
        modifier = modifier
            .clip(shape)
            .pointerInput(reducedMotion) {
                if (reducedMotion) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touchPoint = down.position
                    isTouching = true
                    waitForUpOrCancellation()
                    isTouching = false
                }
            },
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, borderColor ?: palette.hairlineBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .drawWithContent {
                    drawContent()
                    if (glowAlpha > 0.01f && touchPoint != Offset.Unspecified) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowTint.copy(alpha = glowTint.alpha * glowAlpha),
                                    Color.Transparent,
                                ),
                                center = touchPoint,
                                radius = maxOf(size.width, size.height) * 0.72f,
                            ),
                        )
                    }
                }
                .padding(contentPadding),
            content = content,
        )
    }
}
