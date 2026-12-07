package com.noscroll.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noscroll.app.data.MetricsFormatter
import com.noscroll.app.data.usage.AppDayUsage
import com.noscroll.app.data.usage.AppUsageItem
import com.noscroll.app.data.usage.DayUsageSummary
import com.noscroll.app.data.usage.DayWindow
import com.noscroll.app.data.usage.ScreenTimeUiState
import com.noscroll.app.data.usage.UsagePeriod
import com.noscroll.app.data.usage.WeeklyUsageReport
import com.noscroll.app.ui.DeviceOemHelper
import com.noscroll.app.ui.components.AppIconAvatar
import com.noscroll.app.ui.components.AppUsageDetailSheet
import com.noscroll.app.ui.components.LockGlyph
import com.noscroll.app.ui.components.UsageBarsGlyph
import com.noscroll.app.ui.components.UsageShareRibbon
import com.noscroll.app.ui.components.WeeklyUsageBarChart
import com.noscroll.app.ui.components.motion.OdometerText
import com.noscroll.app.ui.components.motion.SpotlightBentoCard
import com.noscroll.app.ui.components.motion.StarBorderButton
import com.noscroll.app.ui.i18n.Strings
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.NoScrollTheme
import java.util.Calendar

private const val COLLAPSED_APP_LIMIT = 10

/**
 * Koruma sekmesinin 2. alt görünümü: Digitox çekirdeğinde sade, yerel Ekran Süresi.
 * İzin verilmediyse yalnızca bu görünüm içinde sakin bir izin kartı gösterilir;
 * Koruma veya Cihaz sekmesinde hiçbir rahatsız edici uyarı oluşturmaz.
 */
@Composable
fun ScreenTimeContent(
    state: ScreenTimeUiState,
    onOpenUsageAccess: () -> Unit,
    onOpenAppInfoForRestricted: () -> Unit,
    onSelectPeriod: (UsagePeriod) -> Unit,
    onToggleWeekDaySelection: (Int) -> Unit,
    onRefresh: () -> Unit,
    getCachedIcon: (String) -> ImageBitmap?,
    onLoadIcon: suspend (String) -> ImageBitmap?,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val scrollState = rememberScrollState()

    var showAllApps by rememberSaveable(state.selectedPeriod, state.selectedDayIndexInWeek) {
        mutableStateOf(false)
    }
    var detailAppPackage by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        if (!state.hasUsagePermission) {
            UsagePermissionCard(
                onOpenUsageAccess = onOpenUsageAccess,
                onOpenAppInfoForRestricted = onOpenAppInfoForRestricted,
            )
            Spacer(modifier = Modifier.height(16.dp))
            return@Column
        }

        // 1. İnce dönem filtresi (Bugün · Dün · 7 Gün) + Yenile
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PeriodFilterChip(
                    label = str.usagePeriodToday,
                    selected = state.selectedPeriod == UsagePeriod.TODAY,
                    onClick = { onSelectPeriod(UsagePeriod.TODAY) },
                    tag = "usage_period_today",
                )
                PeriodFilterChip(
                    label = str.usagePeriodYesterday,
                    selected = state.selectedPeriod == UsagePeriod.YESTERDAY,
                    onClick = { onSelectPeriod(UsagePeriod.YESTERDAY) },
                    tag = "usage_period_yesterday",
                )
                PeriodFilterChip(
                    label = str.usagePeriodSevenDays,
                    selected = state.selectedPeriod == UsagePeriod.SEVEN_DAYS,
                    onClick = { onSelectPeriod(UsagePeriod.SEVEN_DAYS) },
                    tag = "usage_period_7d",
                )
            }

            Text(
                text = if (state.isLoading) str.usageRefreshing else str.usageRefreshAction,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (state.isLoading) palette.textTertiary else palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !state.isLoading, onClick = onRefresh)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("usage_refresh_btn"),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Asimetrik Editoryal Hero Kartı
        UsageHeroCard(
            state = state,
            onToggleWeekDaySelection = onToggleWeekDaySelection,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Uygulamalar Başlığı + 7g toplam bağlamı / Satır Sayısı
        val isUnpinnedSevenDays = state.selectedPeriod == UsagePeriod.SEVEN_DAYS && state.selectedDayIndexInWeek == null
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = str.usageAppsHeader,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                if (isUnpinnedSevenDays) {
                    Text(
                        text = "• ${str.usageAppsWeekSuffix}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                    )
                }
            }
            if (state.displayApps.isNotEmpty()) {
                Text(
                    text = "${state.displayApps.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.textTertiary,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Tek Yüzey Uygulama Listesi veya Boş Durum
        if (state.displayApps.isEmpty() && !state.isLoading) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("usage_empty_card"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                ) {
                    UsageBarsGlyph(
                        tint = palette.textTertiary,
                        accent = palette.accent.copy(alpha = 0.7f),
                        size = 28.dp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = str.usageEmptyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = str.usageEmptyDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else if (state.displayApps.isNotEmpty()) {
            val visibleApps = if (showAllApps || state.displayApps.size <= COLLAPSED_APP_LIMIT) {
                state.displayApps
            } else {
                state.displayApps.take(COLLAPSED_APP_LIMIT)
            }
            val hiddenCount = (state.displayApps.size - visibleApps.size).coerceAtLeast(0)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("usage_app_list_card"),
            ) {
                Column {
                    visibleApps.forEachIndexed { index, item ->
                        AppUsageRow(
                            item = item,
                            getCachedIcon = getCachedIcon,
                            onLoadIcon = onLoadIcon,
                            onClick = { detailAppPackage = item.packageName },
                        )
                        if (index < visibleApps.lastIndex || state.displayApps.size > COLLAPSED_APP_LIMIT) {
                            HorizontalDivider(
                                color = palette.hairlineBorder,
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    if (state.displayApps.size > COLLAPSED_APP_LIMIT) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAllApps = !showAllApps }
                                .padding(vertical = 13.dp)
                                .testTag("usage_toggle_all_apps"),
                        ) {
                            Text(
                                text = if (showAllApps) str.usageShowLessApps else str.usageShowAllApps(hiddenCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Yerel gizlilik dipnotu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            LockGlyph(tint = palette.textTertiary, size = 14.dp)
            Text(
                text = str.usagePermPrivacy,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Seçili uygulama 7 günlük detay alt sayfası
    val report = state.report
    val selectedApp = remember(detailAppPackage, state.displayApps) {
        detailAppPackage?.let { pkg -> state.displayApps.firstOrNull { it.packageName == pkg } }
    }
    if (selectedApp != null && report != null) {
        AppUsageDetailSheet(
            app = selectedApp,
            report = report,
            getCachedIcon = getCachedIcon,
            onLoadIcon = onLoadIcon,
            onDismiss = { detailAppPackage = null },
        )
    }
}

@Composable
private fun UsageHeroCard(
    state: ScreenTimeUiState,
    onToggleWeekDaySelection: (Int) -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val report = state.report

    val pinnedDayIndex = state.selectedDayIndexInWeek?.takeIf { idx ->
        report?.days?.indices?.contains(idx) == true
    }
    val pinnedDay = pinnedDayIndex?.let { idx ->
        report?.days?.getOrNull(idx)
    }

    val eyebrowLabel = when {
        pinnedDay != null -> str.dayFullLabel(
            pinnedDay.window.dayOfWeek,
            pinnedDay.window.dayOfMonth,
            pinnedDay.window.monthIndex,
        ).uppercase()
        state.selectedPeriod == UsagePeriod.TODAY -> str.usageHeroToday
        state.selectedPeriod == UsagePeriod.YESTERDAY -> str.usageHeroYesterday
        else -> str.usageHeroSevenDayAvg
    }

    val formattedHero = MetricsFormatter.formatUsageDuration(state.heroDurationMs, str.isEnglish)
    val heroFontSize = when {
        formattedHero.length >= 11 -> 26.sp
        formattedHero.length >= 8 -> 30.sp
        else -> 34.sp
    }

    SpotlightBentoCard(
        contentPadding = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("usage_summary_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Üst asimetrik satır: solda dönem + büyük süre, sağda bağlam/fark rozeti
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eyebrowLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.textTertiary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OdometerText(
                        value = formattedHero,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = heroFontSize,
                            lineHeight = (heroFontSize.value + 6f).sp,
                        ),
                        color = palette.textPrimary,
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Sağ bağlam rozeti
                when {
                    pinnedDayIndex != null -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleWeekDaySelection(pinnedDayIndex) },
                        ) {
                            Text(
                                text = str.usageClearDaySelection,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    state.selectedPeriod == UsagePeriod.TODAY && state.deltaVsYesterdayMs != null -> {
                        val delta = state.deltaVsYesterdayMs
                        val isDecrease = delta <= 0L
                        val chipBg = if (isDecrease) palette.accentSoft else palette.warningSoft
                        val chipFg = if (isDecrease) palette.accent else palette.warning
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipFg.copy(alpha = 0.32f)),
                        ) {
                            Text(
                                text = MetricsFormatter.formatUsageDelta(delta, str.isEnglish),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = chipFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    state.selectedPeriod == UsagePeriod.SEVEN_DAYS && state.weekTotalMs > 0L -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceHigh,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                        ) {
                            Text(
                                text = str.usageWeekTotalLabel(
                                    MetricsFormatter.formatCompactDuration(state.weekTotalMs, str.isEnglish),
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // İkincil alt bilgi satırı (tekrarsız bağlam: Dün toplamı + açılış veya dokunma ipucu)
            val secondaryCaption = when {
                state.selectedPeriod == UsagePeriod.TODAY -> {
                    val yesterdayMs = report?.yesterday?.totalDurationMs ?: 0L
                    buildList {
                        if (yesterdayMs > 0L) {
                            add(str.usageYesterdayRef(MetricsFormatter.formatUsageDuration(yesterdayMs, str.isEnglish)))
                        }
                        if (state.totalLaunches > 0) {
                            add(str.usageLaunchesLabel(state.totalLaunches))
                        }
                    }.joinToString(" • ").ifEmpty { null }
                }
                state.selectedPeriod == UsagePeriod.SEVEN_DAYS && pinnedDay == null ->
                    str.usageTapDayHint
                state.totalLaunches > 0 ->
                    str.usageLaunchesLabel(state.totalLaunches)
                else -> null
            }

            if (secondaryCaption != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = secondaryCaption,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }

            // Alt görselleştirme: 7 Gün -> etkileşimli sütun grafiği, Bugün/Dün -> ince oransal şerit
            if (state.selectedPeriod == UsagePeriod.SEVEN_DAYS && report != null && report.days.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                WeeklyUsageBarChart(
                    dayWindows = report.days.map { it.window },
                    durationsMs = report.days.map { it.totalDurationMs },
                    averageMs = state.dailyAverageMs,
                    selectedIndex = state.selectedDayIndexInWeek,
                    onSelectDay = onToggleWeekDaySelection,
                    barAreaHeight = 122.dp,
                )
            } else if (state.displayApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                UsageShareRibbon(apps = state.displayApps)
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    item: AppUsageItem,
    getCachedIcon: (String) -> ImageBitmap?,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current

    val targetShare = item.shareFraction.coerceIn(0.03f, 1f)
    val animatedShare by animateFloatAsState(
        targetValue = targetShare,
        animationSpec = MotionTokens.calmSpring(),
        label = "usage_share_${item.packageName}",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppIconAvatar(
                packageName = item.packageName,
                appName = item.appName,
                getCachedIcon = getCachedIcon,
                onLoadIcon = onLoadIcon,
                size = 38.dp,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val metaParts = buildString {
                        if (item.launchCount > 0) {
                            append(str.usageLaunchesLabel(item.launchCount))
                            append(" • ")
                        }
                        append("${item.sharePercent}%")
                    }
                    Text(
                        text = metaParts,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                    if (item.protectedPlatformId != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Text(
                                text = str.usageProtectedBadge,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = palette.accent,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = MetricsFormatter.formatUsageDuration(item.durationMs, str.isEnglish),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = palette.textPrimary,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.surfaceHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedShare)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (item.protectedPlatformId != null) {
                            palette.accent
                        } else {
                            palette.accent.copy(alpha = if (palette.isDark) 0.62f else 0.72f)
                        },
                    ),
            )
        }
    }
}

@Composable
private fun PeriodFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val palette = NoScrollPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) palette.accentSoft else palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.accent.copy(alpha = 0.5f) else palette.hairlineBorder,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) palette.accent else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun UsagePermissionCard(
    onOpenUsageAccess: () -> Unit,
    onOpenAppInfoForRestricted: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val restrictedGuide = remember(str.isEnglish) {
        DeviceOemHelper.getUsageRestrictedSettingsGuideIfNeeded(isEnglish = str.isEnglish)
    }

    SpotlightBentoCard(
        contentPadding = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("usage_permission_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentSoft),
            ) {
                UsageBarsGlyph(
                    tint = palette.textPrimary,
                    accent = palette.accent,
                    size = 24.dp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = str.usagePermTitle,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = str.usagePermDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceLow,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    LockGlyph(tint = palette.accent, size = 15.dp)
                    Text(
                        text = str.usagePermPrivacy,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }

            if (restrictedGuide != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningSoft,
                    border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAppInfoForRestricted),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = restrictedGuide,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = str.guideRestrictedBtn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.warning,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            StarBorderButton(
                text = str.usagePermCta,
                filled = true,
                accentColor = palette.accent,
                onClick = onOpenUsageAccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("btn_open_usage_access"),
            )
        }
    }
}

private fun previewWeeklyReport(): WeeklyUsageReport {
    val minMs = 60_000L
    val dows = listOf(
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY,
        Calendar.MONDAY,
    )
    val totals = listOf(145L, 190L, 165L, 210L, 240L, 222L, 204L)
    val days = dows.mapIndexed { idx, dow ->
        val w = DayWindow(
            dayKey = 20261201 + idx,
            startMs = idx * 86_400_000L,
            endMs = (idx + 1) * 86_400_000L,
            dayOfWeek = dow,
            dayOfMonth = 1 + idx,
            monthIndex = Calendar.DECEMBER,
        )
        DayUsageSummary(
            window = w,
            totalDurationMs = totals[idx] * minMs,
            totalLaunches = 24 + idx * 2,
            apps = listOf(
                AppDayUsage("com.google.android.youtube", (totals[idx] * 0.36).toLong() * minMs, 9),
                AppDayUsage("com.instagram.android", (totals[idx] * 0.24).toLong() * minMs, 11),
                AppDayUsage("com.whatsapp", (totals[idx] * 0.19).toLong() * minMs, 14),
                AppDayUsage("com.android.chrome", (totals[idx] * 0.12).toLong() * minMs, 6),
                AppDayUsage("com.spotify.music", (totals[idx] * 0.09).toLong() * minMs, 4),
            ),
        )
    }
    return WeeklyUsageReport(days = days, generatedAtMs = 0L)
}

private fun previewScreenTimeState(period: UsagePeriod): ScreenTimeUiState {
    val report = previewWeeklyReport()
    val minMs = 60_000L
    val apps = listOf(
        AppUsageItem("com.google.android.youtube", "YouTube", 74 * minMs, 0.36f, 36, 9, "youtube", 14),
        AppUsageItem("com.instagram.android", "Instagram", 49 * minMs, 0.24f, 24, 11, "instagram", 10),
        AppUsageItem("com.whatsapp", "WhatsApp", 39 * minMs, 0.19f, 19, 14),
        AppUsageItem("com.android.chrome", "Chrome", 24 * minMs, 0.12f, 12, 6, "browser", 4),
        AppUsageItem("com.spotify.music", "Spotify", 18 * minMs, 0.09f, 9, 4),
    )
    return ScreenTimeUiState(
        hasUsagePermission = true,
        isLoading = false,
        selectedPeriod = period,
        selectedDayIndexInWeek = if (period == UsagePeriod.SEVEN_DAYS) 4 else null,
        report = report,
        displayApps = apps,
        heroDurationMs = if (period == UsagePeriod.SEVEN_DAYS) report.days[4].totalDurationMs else 204 * minMs,
        totalLaunches = 38,
        deltaVsYesterdayMs = -18 * minMs,
        dailyAverageMs = report.dailyAverageMs,
        weekTotalMs = report.weekTotalMs,
    )
}

@Preview(showBackground = true, name = "ScreenTime Today - Dark", backgroundColor = 0xFF090C0B)
@Composable
fun PreviewScreenTimeTodayDark() {
    NoScrollTheme(darkTheme = true) {
        Box(modifier = Modifier.background(NoScrollPalette.current.background).padding(top = 12.dp)) {
            ScreenTimeContent(
                state = previewScreenTimeState(UsagePeriod.TODAY),
                onOpenUsageAccess = {},
                onOpenAppInfoForRestricted = {},
                onSelectPeriod = {},
                onToggleWeekDaySelection = {},
                onRefresh = {},
                getCachedIcon = { null },
                onLoadIcon = { null },
            )
        }
    }
}

@Preview(showBackground = true, name = "ScreenTime 7-Day - Dark", backgroundColor = 0xFF090C0B)
@Composable
fun PreviewScreenTimeSevenDaysDark() {
    NoScrollTheme(darkTheme = true) {
        Box(modifier = Modifier.background(NoScrollPalette.current.background).padding(top = 12.dp)) {
            ScreenTimeContent(
                state = previewScreenTimeState(UsagePeriod.SEVEN_DAYS),
                onOpenUsageAccess = {},
                onOpenAppInfoForRestricted = {},
                onSelectPeriod = {},
                onToggleWeekDaySelection = {},
                onRefresh = {},
                getCachedIcon = { null },
                onLoadIcon = { null },
            )
        }
    }
}

@Preview(showBackground = true, name = "ScreenTime 7-Day - Light", backgroundColor = 0xFFF7F6F2)
@Composable
fun PreviewScreenTimeSevenDaysLight() {
    NoScrollTheme(darkTheme = false) {
        Box(modifier = Modifier.background(NoScrollPalette.current.background).padding(top = 12.dp)) {
            ScreenTimeContent(
                state = previewScreenTimeState(UsagePeriod.SEVEN_DAYS),
                onOpenUsageAccess = {},
                onOpenAppInfoForRestricted = {},
                onSelectPeriod = {},
                onToggleWeekDaySelection = {},
                onRefresh = {},
                getCachedIcon = { null },
                onLoadIcon = { null },
            )
        }
    }
}
