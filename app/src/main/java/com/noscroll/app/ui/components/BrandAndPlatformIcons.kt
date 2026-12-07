package com.noscroll.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun NoScrollBrandGlyph(
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        // Üst yay
        val topPath = Path().apply {
            moveTo(w * 0.27f, h * 0.36f)
            lineTo(w * 0.27f, h * 0.24f)
            cubicTo(w * 0.27f, h * 0.16f, w * 0.33f, h * 0.14f, w * 0.40f, h * 0.14f)
            lineTo(w * 0.60f, h * 0.14f)
            cubicTo(w * 0.67f, h * 0.14f, w * 0.73f, h * 0.16f, w * 0.73f, h * 0.24f)
            lineTo(w * 0.73f, h * 0.36f)
        }
        drawPath(topPath, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Alt yay
        val bottomPath = Path().apply {
            moveTo(w * 0.73f, h * 0.64f)
            lineTo(w * 0.73f, h * 0.76f)
            cubicTo(w * 0.73f, h * 0.84f, w * 0.67f, h * 0.86f, w * 0.60f, h * 0.86f)
            lineTo(w * 0.40f, h * 0.86f)
            cubicTo(w * 0.33f, h * 0.86f, w * 0.27f, h * 0.84f, w * 0.27f, h * 0.76f)
            lineTo(w * 0.27f, h * 0.64f)
        }
        drawPath(bottomPath, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Yatay durdurma kesiti
        drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.36f, h * 0.50f), stroke * 1.1f, StrokeCap.Round)
        drawLine(accent, Offset(w * 0.64f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), stroke * 1.1f, StrokeCap.Round)

        // Odak noktası
        drawCircle(accent, radius = w * 0.085f, center = Offset(w * 0.50f, h * 0.50f))
    }
}

@Composable
fun PlatformGlyph(
    platformId: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.8.dp.toPx()

        when (platformId) {
            "youtube" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = Stroke(stroke),
                )
                val tri = Path().apply {
                    moveTo(w * 0.42f, h * 0.38f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.62f)
                    close()
                }
                drawPath(tri, tint)
            }
            "instagram" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                    style = Stroke(stroke),
                )
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(stroke))
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.30f))
            }
            "browser" -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(stroke))
                drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), stroke * 0.85f)
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.32f, h * 0.14f),
                    size = Size(w * 0.36f, h * 0.72f),
                    style = Stroke(stroke * 0.85f),
                )
            }
            else -> {
                // TikTok minimalist müzik notası
                val note = Path().apply {
                    moveTo(w * 0.54f, h * 0.18f)
                    lineTo(w * 0.54f, h * 0.66f)
                    cubicTo(w * 0.54f, h * 0.80f, w * 0.32f, h * 0.84f, w * 0.28f, h * 0.70f)
                    cubicTo(w * 0.24f, h * 0.58f, w * 0.38f, h * 0.52f, w * 0.48f, h * 0.57f)
                }
                drawPath(note, tint, style = Stroke(stroke * 1.05f, cap = StrokeCap.Round))
                val flag = Path().apply {
                    moveTo(w * 0.54f, h * 0.20f)
                    cubicTo(w * 0.62f, h * 0.32f, w * 0.70f, h * 0.36f, w * 0.78f, h * 0.36f)
                }
                drawPath(flag, tint, style = Stroke(stroke * 1.05f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun CheckGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.80f, h * 0.28f)
        }
        drawPath(p, tint, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LockGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.8.dp.toPx()
        val arch = Path().apply {
            moveTo(w * 0.32f, h * 0.46f)
            lineTo(w * 0.32f, h * 0.34f)
            cubicTo(w * 0.32f, h * 0.16f, w * 0.68f, h * 0.16f, w * 0.68f, h * 0.34f)
            lineTo(w * 0.68f, h * 0.46f)
        }
        drawPath(arch, tint, style = Stroke(stroke, cap = StrokeCap.Round))
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, h * 0.46f),
            size = Size(w * 0.60f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(stroke),
        )
    }
}

@Composable
fun UsageBarsGlyph(
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.16f
        val radius = CornerRadius(barWidth * 0.45f, barWidth * 0.45f)
        val baseY = h * 0.84f

        // Sol kısa sütun
        val h1 = h * 0.30f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, baseY - h1),
            size = Size(barWidth, h1),
            cornerRadius = radius,
        )
        // Orta orta-boy sütun
        val h2 = h * 0.48f
        drawRoundRect(
            color = tint.copy(alpha = 0.72f),
            topLeft = Offset(w * 0.42f, baseY - h2),
            size = Size(barWidth, h2),
            cornerRadius = radius,
        )
        // Sağ zümrüt vurgu sütunu
        val h3 = h * 0.68f
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.68f, baseY - h3),
            size = Size(barWidth, h3),
            cornerRadius = radius,
        )
        // İnce taban çizgisi
        drawLine(
            color = tint.copy(alpha = 0.40f),
            start = Offset(w * 0.10f, baseY + 1.5.dp.toPx()),
            end = Offset(w * 0.90f, baseY + 1.5.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
