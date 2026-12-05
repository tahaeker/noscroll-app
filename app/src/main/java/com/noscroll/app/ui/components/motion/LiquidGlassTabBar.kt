package com.noscroll.app.ui.components.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion

data class LiquidTabItem(
    val id: String,
    val label: String,
    val showDot: Boolean = false,
)

/**
 * İkonsuz, Liquid Glass tarzı yüzen alt navigasyon barı.
 * - HorizontalPager'ın `currentPage` + `pageOffsetFraction` değerini 1:1 parmakla takip eder.
 * - Sürükleme ortasında cam lens hafifçe yatay esneyip (stretch) parlak üst kenar kırılmasıyla yerleşir.
 * - Metinler lens altındayken sürekli renk ve hafif optik ölçek (1.00 -> 1.04) kazanır.
 * - Sekme geçişinde tek seferlik mikro haptic tık verir.
 */
@Composable
fun LiquidGlassTabBar(
    items: List<LiquidTabItem>,
    currentPage: Int,
    pageOffsetFraction: Float,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current

    // Sekme değişiminde mikro haptic tık (ilk açılış hariç)
    var lastHapticPage by remember { mutableIntStateOf(currentPage) }
    LaunchedEffect(currentPage) {
        if (currentPage != lastHapticPage) {
            lastHapticPage = currentPage
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val continuousPos = LiquidGlassMath.computeContinuousPosition(
        currentPage = currentPage,
        pageOffsetFraction = pageOffsetFraction,
        pageCount = items.size,
    )
    val stretchX = LiquidGlassMath.computeLiquidStretchX(pageOffsetFraction, reducedMotion)
    val stretchY = LiquidGlassMath.computeLiquidStretchY(pageOffsetFraction, reducedMotion)

    val outerShape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(outerShape),
    ) {
        // Dış Liquid Glass kabuk + 1:1 parmak-takipli esneyen cam lens
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val outerCorner = CornerRadius(h / 2f, h / 2f)

            // 1. Dış buzlu cam gövde
            val shellTop = if (palette.isDark) Color(0xE8161E1B) else Color(0xEBFFFFFF)
            val shellBottom = if (palette.isDark) Color(0xF00E1412) else Color(0xF2F3F2EC)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(shellTop, shellBottom)),
                cornerRadius = outerCorner,
            )

            // 2. Dış cam üst-parlak kenar kırılması (specular rim)
            val rimTop = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.95f)
            val rimBottom = if (palette.isDark) Color.White.copy(alpha = 0.04f) else palette.hairlineBorder
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(rimTop, palette.hairlineBorder, rimBottom)),
                cornerRadius = outerCorner,
                style = Stroke(width = 1.dp.toPx()),
            )

            // 3. Kayar Liquid Glass Lens
            val inset = 4.5.dp.toPx()
            val innerWidth = (w - inset * 2f).coerceAtLeast(1f)
            val innerHeight = (h - inset * 2f).coerceAtLeast(1f)
            val tabCount = items.size.coerceAtLeast(1)
            val slotWidth = innerWidth / tabCount

            val lensWidth = (slotWidth * stretchX).coerceAtMost(innerWidth)
            val lensHeight = innerHeight * stretchY
            val idealCenterX = inset + slotWidth * (continuousPos + 0.5f)
            val lensLeft = (idealCenterX - lensWidth / 2f)
                .coerceIn(inset, w - inset - lensWidth)
            val lensTop = (h - lensHeight) / 2f
            val lensCorner = CornerRadius(lensHeight / 2f, lensHeight / 2f)

            // İnce alt derinlik gölgesi / zümrüt yansıması
            drawRoundRect(
                color = if (palette.isDark) {
                    palette.accent.copy(alpha = 0.09f)
                } else {
                    Color.Black.copy(alpha = 0.055f)
                },
                topLeft = Offset(lensLeft, lensTop + 1.5.dp.toPx()),
                size = Size(lensWidth, lensHeight),
                cornerRadius = lensCorner,
            )

            // Cam lens içi parlak geçiş
            val lensTopColor = if (palette.isDark) Color(0xFF283630) else Color(0xFFFFFFFF)
            val lensBottomColor = if (palette.isDark) Color(0xFF1C2722) else Color(0xFFECEBE4)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lensTopColor, lensBottomColor),
                    startY = lensTop,
                    endY = lensTop + lensHeight,
                ),
                topLeft = Offset(lensLeft, lensTop),
                size = Size(lensWidth, lensHeight),
                cornerRadius = lensCorner,
            )

            // Üst kenar cam parlama çizgisi (Liquid Glass specular sheen)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.30f else 0.92f),
                        Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.15f),
                        if (palette.isDark) palette.accent.copy(alpha = 0.18f) else palette.hairlineBorder,
                    ),
                    startY = lensTop,
                    endY = lensTop + lensHeight,
                ),
                topLeft = Offset(lensLeft, lensTop),
                size = Size(lensWidth, lensHeight),
                cornerRadius = lensCorner,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // İkonsuz, sürekli renk ve hafif optik ölçek enterpolasyonlu 4 metin sekmesi
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val proximity = LiquidGlassMath.computeTabProximity(index, continuousPos)
                val isSelected = index == currentPage
                val labelColor = lerp(palette.textSecondary, palette.textPrimary, proximity)
                val opticalScale = if (reducedMotion) 1f else 1f + 0.04f * proximity

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(outerShape)
                        .testTag("tab_${item.id}")
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            onSelectTab(index)
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.graphicsLayer {
                            scaleX = opticalScale
                            scaleY = opticalScale
                        },
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (proximity > 0.55f) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                        )
                        if (item.showDot) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(palette.warning),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Liquid Glass dilinde 2 veya 3 seçenekli yaylı segment kontrolü
 * (Diğer: Uygulama | Görüş, Dil: Türkçe | English, Tema: Sistem | Koyu | Açık).
 */
@Composable
fun LiquidSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
) {
    val palette = NoScrollPalette.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current

    val animatedPos by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = MotionTokens.calmSpring(),
        label = "liquidSegPos_$tagPrefix",
    )
    val pos = if (reducedMotion) selectedIndex.toFloat() else animatedPos
    val fracOffset = pos - kotlin.math.floor(pos)
    val stretchX = LiquidGlassMath.computeLiquidStretchX(fracOffset, reducedMotion)
    val shape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val outerCorner = CornerRadius(h / 2f, h / 2f)

            drawRoundRect(
                color = palette.surfaceLow,
                cornerRadius = outerCorner,
            )
            drawRoundRect(
                color = palette.hairlineBorder,
                cornerRadius = outerCorner,
                style = Stroke(width = 1.dp.toPx()),
            )

            val inset = 3.5.dp.toPx()
            val innerW = (w - inset * 2f).coerceAtLeast(1f)
            val innerH = (h - inset * 2f).coerceAtLeast(1f)
            val count = options.size.coerceAtLeast(1)
            val slotW = innerW / count
            val lensW = (slotW * stretchX).coerceAtMost(innerW)
            val centerX = inset + slotW * (pos + 0.5f)
            val left = (centerX - lensW / 2f).coerceIn(inset, w - inset - lensW)
            val corner = CornerRadius(innerH / 2f, innerH / 2f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(Color(0xFF283630), Color(0xFF1D2723))
                    } else {
                        listOf(Color(0xFFFFFFFF), Color(0xFFECEBE4))
                    },
                    startY = inset,
                    endY = inset + innerH,
                ),
                topLeft = Offset(left, inset),
                size = Size(lensW, innerH),
                cornerRadius = corner,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.90f),
                        palette.hairlineBorder,
                    ),
                    startY = inset,
                    endY = inset + innerH,
                ),
                topLeft = Offset(left, inset),
                size = Size(lensW, innerH),
                cornerRadius = corner,
                style = Stroke(width = 0.9.dp.toPx()),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { idx, label ->
                val proximity = LiquidGlassMath.computeTabProximity(idx, pos)
                val color = lerp(palette.textSecondary, palette.textPrimary, proximity)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .testTag("${tagPrefix}_$idx")
                        .semantics { selected = idx == selectedIndex }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (idx != selectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            }
                        },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (proximity > 0.55f) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = color,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
