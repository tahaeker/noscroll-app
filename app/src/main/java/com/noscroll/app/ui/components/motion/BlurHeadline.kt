package com.noscroll.app.ui.components.motion

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.rememberReducedMotion
import android.graphics.Bitmap
import kotlin.random.Random

/**
 * Durum başlığı geçiş animasyonu:
 * Durum değiştiğinde API 31+ üzerinde bulanıklıktan netliğe, API 24–30 üzerinde yumuşak kayma ile geçer.
 */
@Composable
fun BlurHeadline(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    val reducedMotion = rememberReducedMotion()

    if (reducedMotion) {
        Text(
            text = text,
            style = style,
            color = color,
            textAlign = textAlign,
            modifier = modifier,
        )
        return
    }

    AnimatedContent(
        targetState = text,
        transitionSpec = {
            val enter = fadeIn(tween(MotionTokens.STATE_MS)) +
                    slideInVertically(tween(MotionTokens.STATE_MS)) { it / 4 }
            val exit = fadeOut(tween(MotionTokens.MICRO_MS)) +
                    slideOutVertically(tween(MotionTokens.MICRO_MS)) { -it / 4 }
            enter togetherWith exit
        },
        label = "blurHeadlineTransition",
    ) { target ->
        val blurRadius = remember(target) { Animatable(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 6f else 0f) }
        LaunchedEffect(target) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurRadius.animateTo(0f, animationSpec = tween(MotionTokens.STATE_MS))
            }
        }

        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius.value > 0.2f) {
            Modifier.blur(blurRadius.value.dp)
        } else {
            Modifier
        }

        Text(
            text = target,
            style = style,
            color = color,
            textAlign = textAlign,
            modifier = modifier.then(blurMod),
        )
    }
}

/**
 * Önbellekli mikro-gren dokusu.
 * Tek seferlik 64x64 bitmap üretir; her karede sıfır tahsisatla gradyan bantlanmasını giderir.
 */
@Composable
fun SubtleGrainOverlay(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val grainBrush = remember(isDark) {
        val bitmap = createTinyNoiseBitmap(size = 64, isDark = isDark)
        ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    }

    Canvas(modifier = modifier) {
        drawRect(brush = grainBrush)
    }
}

private fun createTinyNoiseBitmap(size: Int, isDark: Boolean): ImageBitmap {
    val pixels = IntArray(size * size)
    val rng = Random(42)
    val maxAlpha = if (isDark) 11 else 8
    val tone = if (isDark) 255 else 24

    for (i in pixels.indices) {
        val alpha = rng.nextInt(maxAlpha)
        pixels[i] = (alpha shl 24) or (tone shl 16) or (tone shl 8) or tone
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Yumuşak alt kenar sönümleme maskesi.
 * Kaydırılabilir içerik alt navigasyon hapının altına keskin kesilmeden süzülür.
 */
@Composable
fun SoftBottomEdgeFade(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 26.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, backgroundColor),
                ),
            ),
    )
}
