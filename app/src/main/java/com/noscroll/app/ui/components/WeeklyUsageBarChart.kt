package com.noscroll.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noscroll.app.data.MetricsFormatter
import com.noscroll.app.data.usage.AppUsageItem
import com.noscroll.app.data.usage.DayWindow
import com.noscroll.app.ui.i18n.Strings
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.rememberReducedMotion

/**
 * 7 günlük dokunulabilir dikey sütun grafiği.
 * Taste Skill disiplini: tek zümrüt vurgu rengi, kesikli ortalama çizgisi,
 * sıfır görsel gürültü ve tabular rakamlarla dokunarak gün inceleme.
 */
@Composable
fun WeeklyUsageBarChart(
    dayWindows: List<DayWindow>,
    durationsMs: List<Long>,
    averageMs: Long,
    selectedIndex: Int?,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    barAreaHeight: Dp = 122.dp,
    tagPrefix: String = "week_bar",
) {
    if (dayWindows.isEmpty() || durationsMs.size != dayWindows.size) return

    val palette = NoScrollPalette.current
    val str = Strings.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current

    val maxMs = maxOf(
        durationsMs.maxOrNull() ?: 0L,
        averageMs,
        60_000L,
    )
    val avgFraction = if (averageMs > 0L) (averageMs.toFloat() / maxMs.toFloat()).coerceIn(0.06f, 0.96f) else 0f
    val mutedBarColor = if (palette.isDark) Color(0xFF283630) else Color(0xFFD9D8CE)
    val todayIndex = dayWindows.lastIndex

    Column(modifier = modifier.fillMaxWidth()) {
        // Sütun alanı + kesikli ortalama çizgisi
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barAreaHeight),
        ) {
            // Arka plan taban çizgisi ve kesikli ortalama çizgisi
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 18.dp.toPx()
                val usableHeight = (size.height - topPad).coerceAtLeast(1f)

                // İnce alt taban çizgisi
                drawLine(
                    color = palette.hairlineBorder,
                    start = Offset(0f, size.height - 0.5.dp.toPx()),
                    end = Offset(size.width, size.height - 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )

                // Ortalama kesikli çizgisi
                if (avgFraction > 0.01f) {
                    val avgY = size.height - usableHeight * avgFraction
                    drawLine(
                        color = palette.textTertiary.copy(alpha = if (palette.isDark) 0.52f else 0.45f),
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                    )
                }
            }

            // Sağ üstte sessiz ortalama etiketi
            if (averageMs >= 60_000L) {
                Text(
                    text = str.usageAvgAxisLabel(MetricsFormatter.formatCompactDuration(averageMs, str.isEnglish)),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.textTertiary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp),
                )
            }

            // 7 dokunulabilir sütun
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 18.dp),
            ) {
                durationsMs.forEachIndexed { index, durationMs ->
                    val targetFraction = if (durationMs > 0L) {
                        (durationMs.toFloat() / maxMs.toFloat()).coerceIn(0.05f, 1f)
                    } else {
                        0f
                    }
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = MotionTokens.calmSpring(),
                        label = "bar_$index",
                    )
                    val fraction = if (reducedMotion) targetFraction else animatedFraction
                    val isSelected = selectedIndex == index
                    val isToday = index == todayIndex
                    val isHighlighted = isSelected || (selectedIndex == null && isToday && durationMs > 0L)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("${tagPrefix}_$index")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(index)
                            },
                    ) {
                        if (isSelected && durationMs > 0L) {
                            Text(
                                text = MetricsFormatter.formatCompactDuration(durationMs, str.isEnglish),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.accent,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            if (fraction > 0f) {
                                val barShape = RoundedCornerShape(
                                    topStart = 7.dp,
                                    topEnd = 7.dp,
                                    bottomStart = 2.dp,
                                    bottomEnd = 2.dp,
                                )
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .fillMaxHeight(fraction)
                                        .clip(barShape)
                                        .background(
                                            brush = if (isHighlighted) {
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        palette.accent,
                                                        palette.accent.copy(alpha = 0.72f),
                                                    ),
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    colors = listOf(mutedBarColor, mutedBarColor),
                                                )
                                            },
                                        ),
                                )
                            } else {
                                // Veri olmayan gün için sakin 3dp çizgi
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (isSelected) palette.accent.copy(alpha = 0.5f) else palette.hairlineBorder,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Gün etiketleri satırı (Pzt..Paz)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            dayWindows.forEachIndexed { index, window ->
                val isSelected = selectedIndex == index
                val isToday = index == todayIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDay(index)
                        },
                ) {
                    Text(
                        text = str.dayShortName(window.dayOfWeek),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = when {
                            isSelected -> palette.accent
                            isToday -> palette.textPrimary
                            else -> palette.textTertiary
                        },
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> palette.accent
                                    isToday -> palette.accent.copy(alpha = 0.5f)
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Bugün / Dün görünümü için ince oransal dağılım şeridi (en çok kullanılan ilk 4 uygulama + diğer).
 * Gökkuşağı yerine NoScroll'un tek zümrüt ton skalasını kullanır.
 */
@Composable
fun UsageShareRibbon(
    apps: List<AppUsageItem>,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) return
    val palette = NoScrollPalette.current

    val topApps = apps.take(4)
    val topShareSum = topApps.sumOf { it.shareFraction.toDouble() }.toFloat().coerceAtMost(1f)
    val remainderFraction = (1f - topShareSum).coerceAtLeast(0f)

    val segmentColors = listOf(
        palette.accent,
        palette.accent.copy(alpha = if (palette.isDark) 0.56f else 0.62f),
        palette.accent.copy(alpha = if (palette.isDark) 0.30f else 0.34f),
        palette.textTertiary.copy(alpha = 0.42f),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
        ) {
            val totalW = size.width
            val h = size.height
            val gap = 2.dp.toPx()

            drawRoundRect(
                color = palette.surfaceHigh,
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )

            val segments = buildList {
                topApps.forEachIndexed { idx, app ->
                    if (app.shareFraction > 0.01f) {
                        add(app.shareFraction to segmentColors[idx % segmentColors.size])
                    }
                }
                if (remainderFraction > 0.01f) {
                    add(remainderFraction to palette.surfaceHigh)
                }
            }

            val totalGap = gap * (segments.size - 1).coerceAtLeast(0)
            val drawW = (totalW - totalGap).coerceAtLeast(1f)
            var cursorX = 0f

            segments.forEachIndexed { idx, (frac, color) ->
                val segW = (drawW * frac).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cursorX, 0f),
                    size = Size(segW.coerceAtMost(totalW - cursorX), h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
                cursorX += segW + if (idx < segments.lastIndex) gap else 0f
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // İlk 3 uygulama için sade satır içi özet
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            topApps.take(3).forEachIndexed { idx, app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(segmentColors[idx]),
                    )
                    Text(
                        text = "${app.appName} ${app.sharePercent}%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
