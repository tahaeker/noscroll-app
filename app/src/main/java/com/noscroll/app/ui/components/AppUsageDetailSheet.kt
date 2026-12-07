package com.noscroll.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noscroll.app.data.MetricsFormatter
import com.noscroll.app.data.usage.AppUsageItem
import com.noscroll.app.data.usage.WeeklyUsageReport
import com.noscroll.app.ui.i18n.Strings
import com.noscroll.app.ui.theme.NoScrollPalette

/**
 * Herhangi bir uygulamaya dokunulduğunda açılan 7 günlük kullanım detay alt sayfası.
 * AccessibilityGuideSheet ile birebir aynı Material 3 ModalBottomSheet görsel dilindedir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUsageDetailSheet(
    app: AppUsageItem,
    report: WeeklyUsageReport,
    getCachedIcon: (String) -> ImageBitmap?,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val dayWindows = remember(report) { report.days.map { it.window } }
    val sevenDayDurations = remember(report, app.packageName) {
        report.appSevenDayDurations(app.packageName)
    }
    val todayMs = remember(report, app.packageName) { report.appTodayDuration(app.packageName) }
    val avgMs = remember(report, app.packageName) { report.appSevenDayAverage(app.packageName) }
    val opens7d = remember(report, app.packageName) { report.appSevenDayLaunches(app.packageName) }

    var selectedBarIndex by remember(app.packageName) { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("app_usage_detail_sheet"),
        ) {
            // Başlık: Gerçek uygulama ikonu + isim
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppIconAvatar(
                    packageName = app.packageName,
                    appName = app.appName,
                    getCachedIcon = getCachedIcon,
                    onLoadIcon = onLoadIcon,
                    size = 44.dp,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (app.protectedPlatformId != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = str.usageDetailProtected(app.protectedBlockedCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // İnce dikey ayraçlı 3 sütunlu editoryal metrik şeridi
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceLow,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                ) {
                    DetailMetricCell(
                        label = str.usageDetailToday,
                        value = MetricsFormatter.formatUsageDuration(todayMs, str.isEnglish),
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(palette.hairlineBorder),
                    )
                    DetailMetricCell(
                        label = str.usageDetailAvg,
                        value = MetricsFormatter.formatUsageDuration(avgMs, str.isEnglish),
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(palette.hairlineBorder),
                    )
                    DetailMetricCell(
                        label = str.usageDetailOpens,
                        value = "${opens7d}x",
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 7 günlük grafik başlığı + seçili gün etiketi
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = str.usageDetailLastSevenDays,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                val pinnedIdx = selectedBarIndex
                if (pinnedIdx != null && pinnedIdx in dayWindows.indices) {
                    val w = dayWindows[pinnedIdx]
                    val dayText = str.dayFullLabel(w.dayOfWeek, w.dayOfMonth, w.monthIndex)
                    val durText = MetricsFormatter.formatUsageDuration(sevenDayDurations[pinnedIdx], str.isEnglish)
                    Text(
                        text = "$dayText • $durText",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.accent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            WeeklyUsageBarChart(
                dayWindows = dayWindows,
                durationsMs = sevenDayDurations,
                averageMs = avgMs,
                selectedIndex = selectedBarIndex,
                onSelectDay = { idx ->
                    selectedBarIndex = if (selectedBarIndex == idx) null else idx
                },
                barAreaHeight = 114.dp,
                tagPrefix = "detail_bar",
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = palette.hairlineBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LockGlyph(tint = palette.textTertiary, size = 14.dp)
                Text(
                    text = str.usageDetailFooter,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = NoScrollPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = if (highlighted) palette.accent else palette.textPrimary,
            maxLines = 1,
        )
    }
}

/**
 * Gerçek Android uygulama ikonunu bellek önbelleğinden anlık veya IO thread'den asenkron yükler.
 * Yüklenemezse temiz harf monogramı gösterir.
 */
@Composable
fun AppIconAvatar(
    packageName: String,
    appName: String,
    getCachedIcon: (String) -> ImageBitmap?,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
) {
    val palette = NoScrollPalette.current
    var bitmap by remember(packageName) { mutableStateOf(getCachedIcon(packageName)) }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = onLoadIcon(packageName)
        }
    }

    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(palette.surfaceHigh),
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Text(
                text = appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textSecondary,
            )
        }
    }
}
