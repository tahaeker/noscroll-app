package com.noscroll.app.ui.components.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.rememberReducedMotion

/**
 * Tabular rakamlı (`tnum`) basamak kaydırmalı sayaç bileşeni.
 */
@Composable
fun OdometerText(
    value: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val tabularStyle = style.copy(fontFeatureSettings = "tnum")

    if (reducedMotion) {
        Text(
            text = value,
            style = tabularStyle,
            color = color,
            modifier = modifier,
        )
        return
    }

    Row(modifier = modifier) {
        value.forEachIndexed { index, char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    val enter = slideInVertically(tween(MotionTokens.STATE_MS)) { it / 2 } +
                            fadeIn(tween(MotionTokens.STATE_MS))
                    val exit = slideOutVertically(tween(MotionTokens.STATE_MS)) { -it / 2 } +
                            fadeOut(tween(MotionTokens.MICRO_MS))
                    enter togetherWith exit
                },
                label = "odometer_$index",
            ) { digit ->
                Text(
                    text = digit.toString(),
                    style = tabularStyle,
                    color = color,
                )
            }
        }
    }
}
