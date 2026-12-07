package com.noscroll.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noscroll.app.BuildConfig
import com.noscroll.app.data.AppLanguage
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.FeedbackCategory
import com.noscroll.app.data.MetricsFormatter
import com.noscroll.app.data.ThemeMode
import com.noscroll.app.data.usage.ScreenTimeUiState
import com.noscroll.app.data.usage.UsagePeriod
import com.noscroll.app.service.AccessibilityBindingState
import com.noscroll.app.ui.DeviceOemHelper
import com.noscroll.app.ui.components.AccessibilityGuideSheet
import com.noscroll.app.ui.components.CheckGlyph
import com.noscroll.app.ui.components.LockGlyph
import com.noscroll.app.ui.components.NoScrollBrandGlyph
import com.noscroll.app.ui.components.PlatformGlyph
import com.noscroll.app.ui.components.motion.BlurHeadline
import com.noscroll.app.ui.components.motion.ClickSparkBox
import com.noscroll.app.ui.components.motion.FocusOrbHero
import com.noscroll.app.ui.components.motion.LiquidGlassTabBar
import com.noscroll.app.ui.components.motion.LiquidSegmentedControl
import com.noscroll.app.ui.components.motion.LiquidTabItem
import com.noscroll.app.ui.components.motion.OdometerText
import com.noscroll.app.ui.components.motion.ProtectionVisualState
import com.noscroll.app.ui.components.motion.ShinyStatusBadge
import com.noscroll.app.ui.components.motion.SoftBottomEdgeFade
import com.noscroll.app.ui.components.motion.SpotlightBentoCard
import com.noscroll.app.ui.components.motion.StarBorderButton
import com.noscroll.app.ui.components.motion.SubtleGrainOverlay
import com.noscroll.app.ui.i18n.LocalAppStrings
import com.noscroll.app.ui.i18n.Strings
import com.noscroll.app.ui.i18n.stringsFor
import com.noscroll.app.ui.theme.MotionTokens
import com.noscroll.app.ui.theme.NoScrollPalette
import com.noscroll.app.ui.theme.NoScrollTheme
import com.noscroll.app.ui.viewmodel.MainUiState
import com.noscroll.app.ui.viewmodel.SetupPromptMode
import com.noscroll.app.ui.viewmodel.SystemStatusState
import kotlinx.coroutines.launch

data class MainScreenActions(
    val onOpenAccessibility: () -> Unit,
    val onOpenAppInfoForRestricted: () -> Unit,
    val onRequestNotification: () -> Unit,
    val onRequestBatteryIgnore: () -> Unit,
    val onOpenOemSettings: () -> Unit,
    val onTogglePlatform: (platformId: String, enabled: Boolean) -> Unit,
    val onPauseForMinutes: (minutes: Int) -> Unit,
    val onResumeProtection: () -> Unit,
    val onSelectLanguage: (AppLanguage) -> Unit,
    val onSelectTheme: (ThemeMode) -> Unit,
    val onToggleHideNotification: (Boolean) -> Unit,
    val onResetAllMetrics: () -> Unit,
    val onExportStatsToGmail: () -> Unit,
    val onSendFeedbackToGmail: (category: FeedbackCategory, title: String, description: String, includeStats: Boolean) -> Unit,
    val onOpenUsageAccess: () -> Unit = {},
    val onScreenTimeVisibilityChanged: (Boolean) -> Unit = {},
    val onSelectUsagePeriod: (UsagePeriod) -> Unit = {},
    val onToggleWeekDaySelection: (Int) -> Unit = {},
    val onRefreshScreenTime: () -> Unit = {},
    val onLoadAppIcon: suspend (String) -> ImageBitmap? = { null },
    val getCachedAppIcon: (String) -> ImageBitmap? = { null },
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoScrollAppRoot(
    uiState: MainUiState,
    actions: MainScreenActions,
    screenTimeState: ScreenTimeUiState = ScreenTimeUiState(),
) {
    val localized = stringsFor(uiState.config.language)

    CompositionLocalProvider(LocalAppStrings provides localized) {
        val palette = NoScrollPalette.current
        val str = Strings.current
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
        val coroutineScope = rememberCoroutineScope()

        var sparkCount by rememberSaveable { mutableIntStateOf(0) }
        var selectedPauseMinutes by rememberSaveable { mutableIntStateOf(15) }
        var showA11yGuideSheet by rememberSaveable { mutableStateOf(false) }
        var overviewSubTab by rememberSaveable { mutableIntStateOf(0) }

        LaunchedEffect(pagerState.currentPage, overviewSubTab) {
            actions.onScreenTimeVisibilityChanged(pagerState.currentPage == 0 && overviewSubTab == 1)
        }

        val tabs = listOf(
            LiquidTabItem(id = "overview", label = str.tabOverview),
            LiquidTabItem(id = "platforms", label = str.tabPlatforms),
            LiquidTabItem(id = "device", label = str.tabDevice, showDot = uiState.system.needsRequiredAttention),
            LiquidTabItem(id = "more", label = str.tabMore),
        )

        val topGlowColor = when (uiState.visualState) {
            ProtectionVisualState.ACTIVE -> palette.accent
            ProtectionVisualState.PAUSED -> palette.warning
            ProtectionVisualState.INACTIVE -> palette.danger
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            // Üst sakin atmosfer + mikro-gren dokusu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                topGlowColor.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            ) {
                SubtleGrainOverlay(
                    isDark = palette.isDark,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                TopBrandHeader(
                    visualState = uiState.visualState,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )

                // Parmakla sağa-sola 1:1 kaydırılabilir 4 ekran (HorizontalPager)
                Box(modifier = Modifier.weight(1f)) {
                    HorizontalPager(
                        state = pagerState,
                        beyondBoundsPageCount = 1,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("main_horizontal_pager"),
                    ) { page ->
                        when (page) {
                            0 -> OverviewPage(
                                uiState = uiState,
                                screenTimeState = screenTimeState,
                                subTabIndex = overviewSubTab,
                                onSelectSubTab = { overviewSubTab = it },
                                sparkTrigger = sparkCount,
                                selectedPauseMinutes = selectedPauseMinutes,
                                onSelectPauseMinutes = { selectedPauseMinutes = it },
                                onPrimaryHeroClick = {
                                    when {
                                        !uiState.system.isAccessibilityActive -> showA11yGuideSheet = true
                                        uiState.config.isPaused() -> {
                                            sparkCount++
                                            actions.onResumeProtection()
                                        }
                                        else -> {
                                            sparkCount++
                                            actions.onPauseForMinutes(selectedPauseMinutes)
                                        }
                                    }
                                },
                                onJumpToDevice = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                },
                                onExportStatsToGmail = actions.onExportStatsToGmail,
                                onOpenUsageAccess = actions.onOpenUsageAccess,
                                onOpenAppInfoForRestricted = actions.onOpenAppInfoForRestricted,
                                onSelectUsagePeriod = actions.onSelectUsagePeriod,
                                onToggleWeekDaySelection = actions.onToggleWeekDaySelection,
                                onRefreshScreenTime = actions.onRefreshScreenTime,
                                getCachedAppIcon = actions.getCachedAppIcon,
                                onLoadAppIcon = actions.onLoadAppIcon,
                            )
                            1 -> PlatformsPage(
                                uiState = uiState,
                                onTogglePlatform = actions.onTogglePlatform,
                            )
                            2 -> DevicePage(
                                uiState = uiState,
                                onOpenAccessibilityGuide = { showA11yGuideSheet = true },
                                onRequestNotification = actions.onRequestNotification,
                                onRequestBatteryIgnore = actions.onRequestBatteryIgnore,
                                onOpenOemSettings = actions.onOpenOemSettings,
                            )
                            else -> MorePage(
                                uiState = uiState,
                                onSelectLanguage = actions.onSelectLanguage,
                                onSelectTheme = actions.onSelectTheme,
                                onToggleHideNotification = actions.onToggleHideNotification,
                                onResetAllMetrics = actions.onResetAllMetrics,
                                onExportStatsToGmail = actions.onExportStatsToGmail,
                                onSendFeedbackToGmail = actions.onSendFeedbackToGmail,
                            )
                        }
                    }

                    SoftBottomEdgeFade(
                        backgroundColor = palette.background,
                        height = 20.dp,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                // İkonsuz Liquid Glass Alt Navigasyon (1:1 parmak takipli)
                LiquidGlassTabBar(
                    items = tabs,
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    onSelectTab = { index ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                page = index,
                                animationSpec = MotionTokens.calmSpring(),
                            )
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                )
            }

            if (showA11yGuideSheet) {
                AccessibilityGuideSheet(
                    bindingState = uiState.system.accessibilityState,
                    oemProfile = uiState.oemProfile,
                    restrictedSettingsGuide = uiState.restrictedSettingsGuide,
                    onDismiss = { showA11yGuideSheet = false },
                    onGoToAccessibility = actions.onOpenAccessibility,
                    onOpenAppInfoForRestricted = actions.onOpenAppInfoForRestricted,
                )
            }
        }
    }
}

@Composable
private fun TopBrandHeader(
    visualState: ProtectionVisualState,
    modifier: Modifier = Modifier,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NoScrollBrandGlyph(
                tint = palette.textPrimary,
                accent = palette.accent,
                size = 26.dp,
            )
            Text(
                text = "NoScroll",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.testTag("brand_title"),
            )
        }

        ShinyStatusBadge(
            label = str.localBadge,
            dotColor = palette.accent,
            shimmer = visualState == ProtectionVisualState.ACTIVE,
        )
    }
}

@Composable
private fun OverviewPage(
    uiState: MainUiState,
    screenTimeState: ScreenTimeUiState,
    subTabIndex: Int,
    onSelectSubTab: (Int) -> Unit,
    sparkTrigger: Int,
    selectedPauseMinutes: Int,
    onSelectPauseMinutes: (Int) -> Unit,
    onPrimaryHeroClick: () -> Unit,
    onJumpToDevice: () -> Unit,
    onExportStatsToGmail: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAppInfoForRestricted: () -> Unit,
    onSelectUsagePeriod: (UsagePeriod) -> Unit,
    onToggleWeekDaySelection: (Int) -> Unit,
    onRefreshScreenTime: () -> Unit,
    getCachedAppIcon: (String) -> ImageBitmap?,
    onLoadAppIcon: suspend (String) -> ImageBitmap?,
) {
    val str = Strings.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Koruma | Ekran Süresi — Liquid Glass alt segment seçici (MorePage ile tutarlı dil)
        LiquidSegmentedControl(
            options = listOf(str.subTabShield, str.subTabScreenTime),
            selectedIndex = subTabIndex,
            onSelect = onSelectSubTab,
            tagPrefix = "overview_subtab",
            height = 40.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Crossfade(
            targetState = subTabIndex,
            animationSpec = tween(MotionTokens.STATE_MS),
            label = "overviewSubTabCrossfade",
            modifier = Modifier.weight(1f),
        ) { activeSub ->
            if (activeSub == 0) {
                ShieldOverviewContent(
                    uiState = uiState,
                    sparkTrigger = sparkTrigger,
                    selectedPauseMinutes = selectedPauseMinutes,
                    onSelectPauseMinutes = onSelectPauseMinutes,
                    onPrimaryHeroClick = onPrimaryHeroClick,
                    onJumpToDevice = onJumpToDevice,
                    onExportStatsToGmail = onExportStatsToGmail,
                )
            } else {
                ScreenTimeContent(
                    state = screenTimeState,
                    onOpenUsageAccess = onOpenUsageAccess,
                    onOpenAppInfoForRestricted = onOpenAppInfoForRestricted,
                    onSelectPeriod = onSelectUsagePeriod,
                    onToggleWeekDaySelection = onToggleWeekDaySelection,
                    onRefresh = onRefreshScreenTime,
                    getCachedIcon = getCachedAppIcon,
                    onLoadIcon = onLoadAppIcon,
                )
            }
        }
    }
}

@Composable
private fun ShieldOverviewContent(
    uiState: MainUiState,
    sparkTrigger: Int,
    selectedPauseMinutes: Int,
    onSelectPauseMinutes: (Int) -> Unit,
    onPrimaryHeroClick: () -> Unit,
    onJumpToDevice: () -> Unit,
    onExportStatsToGmail: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val scrollState = rememberScrollState()

    val (headline, subtitle, ctaText, ctaAccent) = when {
        uiState.system.isAccessibilityNeedsRebind -> Quad(
            str.statusRebind,
            str.descRebind,
            str.ctaRebind,
            palette.warning,
        )
        !uiState.system.isAccessibilityActive ->
            if (uiState.system.setupPromptMode == SetupPromptMode.RECONNECT) {
                // Daha önce kurulmuş ama kapanmış: panik yerine sakin "yeniden bağlan" tonu.
                Quad(str.statusRebind, str.descReconnectDisabled, str.ctaEnable, palette.warning)
            } else {
                Quad(str.statusInactive, str.descInactive, str.ctaEnable, palette.accent)
            }
        uiState.config.isPaused() -> Quad(
            str.statusPaused,
            str.descPaused,
            str.ctaResume,
            palette.warning,
        )
        else -> Quad(
            str.statusActive,
            str.descActive(uiState.enabledPlatformCount),
            str.ctaPause(selectedPauseMinutes),
            palette.accent,
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        ClickSparkBox(
            sparkTrigger = sparkTrigger,
            sparkColor = ctaAccent,
            modifier = Modifier.size(144.dp),
        ) {
            FocusOrbHero(
                state = uiState.visualState,
                onClick = onPrimaryHeroClick,
                size = 136.dp,
                modifier = Modifier.testTag("focus_orb_hero"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        BlurHeadline(
            text = headline,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
            modifier = Modifier.testTag("status_headline"),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        StarBorderButton(
            text = ctaText,
            onClick = onPrimaryHeroClick,
            accentColor = ctaAccent,
            filled = !uiState.system.isAccessibilityActive,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("primary_cta_button"),
        )

        if (uiState.system.isAccessibilityActive && !uiState.config.isPaused()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(5, 15, 30).forEach { mins ->
                    val active = selectedPauseMinutes == mins
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) palette.accentSoft else palette.surface,
                        border = BorderStroke(1.dp, if (active) palette.accent.copy(alpha = 0.5f) else palette.hairlineBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectPauseMinutes(mins) }
                            .testTag("pause_option_$mins"),
                    ) {
                        Text(
                            text = "$mins ${str.minuteUnit}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (active) palette.accent else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val savedTimeLabel = MetricsFormatter.formatSavedTime(
            blockedSessions = uiState.metrics.totalBlockedSessions,
            isEnglish = str.isEnglish,
        )
        val savedTimeFontSize = when {
            savedTimeLabel.length >= 11 -> 21.sp
            savedTimeLabel.length >= 8 -> 24.sp
            else -> 30.sp
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            SpotlightBentoCard(
                contentPadding = 16.dp,
                modifier = Modifier
                    .weight(1.32f)
                    .fillMaxHeight()
                    .testTag("bento_saved_time"),
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Text(
                        text = str.savedTimeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OdometerText(
                        value = savedTimeLabel,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = savedTimeFontSize,
                            lineHeight = (savedTimeFontSize.value + 6f).sp,
                        ),
                        color = palette.accent,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = str.perSessionHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary,
                        )
                        Text(
                            text = "Gmail →",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onExportStatsToGmail)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("bento_export_gmail_link"),
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                SpotlightBentoCard(
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bento_today_count"),
                ) {
                    Column {
                        Text(
                            text = str.todayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OdometerText(
                            value = uiState.metrics.todayBlockedSessions.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                        )
                    }
                }

                SpotlightBentoCard(
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bento_total_count"),
                ) {
                    Column {
                        Text(
                            text = str.totalSessionsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OdometerText(
                            value = uiState.metrics.totalBlockedSessions.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            }
        }

        if (uiState.system.needsRequiredAttention) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceLow,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onJumpToDevice)
                    .testTag("setup_banner_row"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 50.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = str.stepA11yTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${uiState.oemProfile.accessibilityMenuPath} ${str.guideSuffix}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = str.setupAction,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PlatformsPage(
    uiState: MainUiState,
    onTogglePlatform: (platformId: String, enabled: Boolean) -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val scrollState = rememberScrollState()

    val platformSum = (uiState.metrics.youtubeBlocked +
            uiState.metrics.instagramBlocked +
            uiState.metrics.browserBlocked +
            uiState.metrics.tiktokBlocked).coerceAtLeast(1L)

    val rows = listOf(
        PlatformRowSpec(
            id = "youtube",
            title = "YouTube Shorts",
            subtitle = str.ytSub(uiState.metrics.youtubeBlocked),
            count = uiState.metrics.youtubeBlocked,
            enabled = uiState.config.youtubeEnabled,
        ),
        PlatformRowSpec(
            id = "instagram",
            title = "Instagram Reels",
            subtitle = str.igSub(uiState.metrics.instagramBlocked),
            count = uiState.metrics.instagramBlocked,
            enabled = uiState.config.instagramEnabled,
        ),
        PlatformRowSpec(
            id = "browser",
            title = if (str.isEnglish) "Web Browsers" else "Web Tarayıcıları",
            subtitle = str.brSub(uiState.metrics.browserBlocked),
            count = uiState.metrics.browserBlocked,
            enabled = uiState.config.browserEnabled,
        ),
        PlatformRowSpec(
            id = "tiktok",
            title = "TikTok",
            subtitle = str.ttSub(uiState.metrics.tiktokBlocked),
            count = uiState.metrics.tiktokBlocked,
            enabled = uiState.config.tiktokEnabled,
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = str.platformsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = str.platformsSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                rows.forEachIndexed { index, row ->
                    val targetShare = if (row.count > 0L) (row.count.toFloat() / platformSum.toFloat()).coerceIn(0.04f, 1f) else 0f
                    val animatedShare by animateFloatAsState(
                        targetValue = targetShare,
                        animationSpec = MotionTokens.calmSpring(),
                        label = "share_${row.id}",
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTogglePlatform(row.id, !row.enabled) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (row.enabled) palette.accentSoft else palette.surfaceHigh),
                            ) {
                                PlatformGlyph(
                                    platformId = row.id,
                                    tint = if (row.enabled) palette.accent else palette.textTertiary,
                                    size = 20.dp,
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = row.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Switch(
                                checked = row.enabled,
                                onCheckedChange = { onTogglePlatform(row.id, it) },
                                modifier = Modifier.testTag("switch_${row.id}"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.surfaceHigh,
                                    uncheckedBorderColor = palette.hairlineBorder,
                                ),
                            )
                        }

                        if (row.count > 0L) {
                            Spacer(modifier = Modifier.height(10.dp))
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
                                        .background(if (row.enabled) palette.accent else palette.textTertiary),
                                )
                            }
                        }
                    }

                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            color = palette.hairlineBorder,
                            thickness = 1.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            LockGlyph(tint = palette.textTertiary, size = 16.dp)
            Text(
                text = str.platformsPrivacyNote,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DevicePage(
    uiState: MainUiState,
    onOpenAccessibilityGuide: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestBatteryIgnore: () -> Unit,
    onOpenOemSettings: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val scrollState = rememberScrollState()

    val a11yStepActionLabel = when (uiState.system.accessibilityState) {
        AccessibilityBindingState.ACTIVE_BOUND -> str.badgeBound
        AccessibilityBindingState.ENABLED_BUT_UNBOUND -> str.badgeRebind
        AccessibilityBindingState.NOT_ENABLED -> str.badgeSetup
    }
    val a11yStepSubtitle = when (uiState.system.accessibilityState) {
        AccessibilityBindingState.ACTIVE_BOUND -> str.stepA11yActive
        AccessibilityBindingState.ENABLED_BUT_UNBOUND -> str.stepA11yRebind(uiState.oemProfile.accessibilityMenuPath)
        AccessibilityBindingState.NOT_ENABLED -> str.stepA11yPath(uiState.oemProfile.accessibilityMenuPath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = str.deviceTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
            )
            Text(
                text = if (uiState.system.isProtectionReady) str.badgeReady else str.badgeSetup,
                style = MaterialTheme.typography.titleMedium,
                color = if (uiState.system.isProtectionReady) palette.accent else palette.warning,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_stepper_card"),
        ) {
            Column {
                SetupStepRow(
                    stepNumber = "1",
                    title = str.stepA11yTitle,
                    subtitle = a11yStepSubtitle,
                    completed = uiState.system.isAccessibilityActive,
                    warning = uiState.system.isAccessibilityNeedsRebind,
                    actionLabel = a11yStepActionLabel,
                    onClick = onOpenAccessibilityGuide,
                    tag = "step_accessibility",
                )
                HorizontalDivider(color = palette.hairlineBorder, modifier = Modifier.padding(horizontal = 16.dp))
                SetupStepRow(
                    stepNumber = "2",
                    title = "${str.stepNotifTitle} · ${str.optionalBadge}",
                    subtitle = str.stepNotifSub,
                    completed = uiState.system.isNotificationGranted,
                    warning = false,
                    actionLabel = if (uiState.system.isNotificationGranted) str.badgeReady else str.badgeSetup,
                    onClick = onRequestNotification,
                    tag = "step_notification",
                )
                HorizontalDivider(color = palette.hairlineBorder, modifier = Modifier.padding(horizontal = 16.dp))
                SetupStepRow(
                    stepNumber = "3",
                    title = "${str.stepBatteryTitle} · ${str.optionalBadge}",
                    subtitle = uiState.oemProfile.stepBatterySubtitle,
                    completed = uiState.system.isBatteryIgnored,
                    warning = false,
                    actionLabel = if (uiState.system.isBatteryIgnored) str.badgeReady else str.badgeSetup,
                    onClick = onRequestBatteryIgnore,
                    tag = "step_battery",
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SpotlightBentoCard(
            contentPadding = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("oem_card"),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = uiState.oemProfile.cardTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (uiState.system.isBatteryIgnored) str.batteryReadyDesc else uiState.oemProfile.inactiveDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedActionChip(
                        label = if (uiState.system.isBatteryIgnored) str.batteryUnrestrictedBtn else str.batteryPermissionBtn,
                        highlighted = !uiState.system.isBatteryIgnored,
                        onClick = onRequestBatteryIgnore,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedActionChip(
                        label = uiState.oemProfile.secondaryButtonLabel.take(26),
                        highlighted = false,
                        onClick = onOpenOemSettings,
                        modifier = Modifier.weight(1.25f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceLow,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_verification_card"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                ) {
                    LockGlyph(tint = palette.accent, size = 16.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = str.zeroInternetTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = str.zeroInternetDesc(BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MorePage(
    uiState: MainUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleHideNotification: (Boolean) -> Unit,
    onResetAllMetrics: () -> Unit,
    onExportStatsToGmail: () -> Unit,
    onSendFeedbackToGmail: (FeedbackCategory, String, String, Boolean) -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val scrollState = rememberScrollState()

    var subTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    var selectedCategory by rememberSaveable { mutableStateOf(FeedbackCategory.FEATURE_REQUEST) }
    var feedbackTitle by rememberSaveable { mutableStateOf("") }
    var feedbackDesc by rememberSaveable { mutableStateOf("") }
    var includeStatsInFeedback by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = str.moreTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Uygulama Ayarları | Görüş — Liquid Glass alt segment seçici (sıfır kaydırma!)
        LiquidSegmentedControl(
            options = listOf(str.subTabApp, str.subTabFeedback),
            selectedIndex = subTabIndex,
            onSelect = { subTabIndex = it },
            tagPrefix = "more_subtab",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Crossfade(
            targetState = subTabIndex,
            animationSpec = tween(MotionTokens.STATE_MS),
            label = "moreSubTabCrossfade",
        ) { activeSub ->
            if (activeSub == 0) {
                // ALT BÖLÜM 1: UYGULAMA AYARLARI
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SpotlightBentoCard(
                        contentPadding = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_preferences_card"),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = str.languageLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                LiquidSegmentedControl(
                                    options = listOf("Türkçe", "English"),
                                    selectedIndex = if (uiState.config.language == AppLanguage.EN) 1 else 0,
                                    onSelect = { idx ->
                                        onSelectLanguage(if (idx == 1) AppLanguage.EN else AppLanguage.TR)
                                    },
                                    tagPrefix = "lang_opt",
                                    height = 42.dp,
                                )
                            }

                            HorizontalDivider(color = palette.hairlineBorder)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = str.themeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                val themeIdx = when (uiState.config.themeMode) {
                                    ThemeMode.SYSTEM -> 0
                                    ThemeMode.DARK -> 1
                                    ThemeMode.LIGHT -> 2
                                }
                                LiquidSegmentedControl(
                                    options = listOf(str.themeSystem, str.themeDark, str.themeLight),
                                    selectedIndex = themeIdx,
                                    onSelect = { idx ->
                                        val next = when (idx) {
                                            1 -> ThemeMode.DARK
                                            2 -> ThemeMode.LIGHT
                                            else -> ThemeMode.SYSTEM
                                        }
                                        onSelectTheme(next)
                                    },
                                    tagPrefix = "theme_opt",
                                    height = 42.dp,
                                )
                            }

                            HorizontalDivider(color = palette.hairlineBorder)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = str.hideNotificationLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = str.hideNotificationSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = uiState.config.hidePersistentNotification,
                                    onCheckedChange = onToggleHideNotification,
                                    modifier = Modifier.testTag("switch_hide_notification"),
                                )
                            }
                        }
                    }

                    // Onaylı Sayaç Sıfırlama Kartı
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = str.resetMetricsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = str.resetMetricsSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.dangerSoft,
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showResetDialog = true }
                                    .testTag("btn_reset_metrics"),
                            ) {
                                Text(
                                    text = str.resetBtn,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.danger,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = "NoScroll v${BuildConfig.VERSION_NAME} • ${str.localBadge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
            } else {
                // ALT BÖLÜM 2: İSTEK & GÖRÜŞLER + GMAIL İSTATİSTİK AKTARIMI
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpotlightBentoCard(
                        contentPadding = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_card"),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = str.feedbackTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                FeedbackCategory.entries.forEach { cat ->
                                    val active = selectedCategory == cat
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (active) palette.accentSoft else palette.surfaceHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) palette.accent.copy(alpha = 0.5f) else palette.hairlineBorder,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { selectedCategory = cat }
                                            .testTag("feedback_cat_${cat.code}"),
                                    ) {
                                        Text(
                                            text = str.categoryShortLabel(cat),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = if (active) palette.accent else palette.textSecondary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        )
                                    }
                                }
                            }

                            val textFieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.hairlineBorder,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                cursorColor = palette.accent,
                            )

                            OutlinedTextField(
                                value = feedbackTitle,
                                onValueChange = { if (it.length <= 80) feedbackTitle = it },
                                label = { Text(str.feedbackSubjectLabel) },
                                placeholder = { Text(str.feedbackSubjectHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_title_input"),
                            )

                            OutlinedTextField(
                                value = feedbackDesc,
                                onValueChange = { if (it.length <= 1000) feedbackDesc = it },
                                label = { Text(str.feedbackDescLabel) },
                                placeholder = { Text(str.feedbackDescHint) },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_desc_input"),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { includeStatsInFeedback = !includeStatsInFeedback },
                            ) {
                                Text(
                                    text = str.includeStatsLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = includeStatsInFeedback,
                                    onCheckedChange = { includeStatsInFeedback = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.onAccent,
                                        checkedTrackColor = palette.accent,
                                        uncheckedThumbColor = palette.textSecondary,
                                        uncheckedTrackColor = palette.surfaceHigh,
                                        uncheckedBorderColor = palette.hairlineBorder,
                                    ),
                                )
                            }

                            StarBorderButton(
                                text = str.sendGmailBtn,
                                filled = true,
                                accentColor = palette.accent,
                                onClick = {
                                    onSendFeedbackToGmail(
                                        selectedCategory,
                                        feedbackTitle,
                                        feedbackDesc,
                                        includeStatsInFeedback,
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_send_feedback_gmail"),
                            )
                        }
                    }

                    OutlinedActionChip(
                        label = str.exportStatsOnlyBtn,
                        highlighted = false,
                        onClick = onExportStatsToGmail,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_export_stats_gmail"),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text(str.resetDialogTitle) },
            text = { Text(str.resetDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetAllMetrics()
                    },
                    modifier = Modifier.testTag("confirm_reset_btn"),
                ) {
                    Text(str.confirmResetBtn, color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("cancel_reset_btn"),
                ) {
                    Text(str.cancelBtn, color = palette.textSecondary)
                }
            },
            modifier = Modifier.testTag("reset_confirm_dialog"),
        )
    }
}

@Composable
private fun SetupStepRow(
    stepNumber: String,
    title: String,
    subtitle: String,
    completed: Boolean,
    warning: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    tag: String,
) {
    val palette = NoScrollPalette.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        completed -> palette.accentSoft
                        warning -> palette.warningSoft
                        else -> palette.surfaceHigh
                    },
                ),
        ) {
            if (completed) {
                CheckGlyph(tint = palette.accent, size = 15.dp)
            } else {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (warning) palette.warning else palette.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (warning) palette.warning else palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = when {
                completed -> palette.accent
                warning -> palette.warning
                else -> palette.textPrimary
            },
        )
    }
}

@Composable
private fun OutlinedActionChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoScrollPalette.current
    val shape = RoundedCornerShape(12.dp)

    Surface(
        shape = shape,
        color = if (highlighted) palette.accentSoft else palette.surfaceHigh,
        border = BorderStroke(1.dp, if (highlighted) palette.accent.copy(alpha = 0.5f) else palette.hairlineBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) palette.accent else palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class PlatformRowSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val count: Long,
    val enabled: Boolean,
)

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Preview(showBackground = true, name = "Obsidian Dark - 4 Tabs")
@Composable
private fun PreviewV22Dark() {
    NoScrollTheme(darkTheme = true) {
        NoScrollAppRoot(
            uiState = previewUiState(),
            actions = MainScreenActions({}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, { _, _, _, _ -> }),
        )
    }
}

private fun previewUiState() = MainUiState(
    config = AppSettings.ConfigSnapshot(
        youtubeEnabled = true,
        instagramEnabled = true,
        browserEnabled = true,
        tiktokEnabled = false,
        pausedUntilTimestamp = 0L,
        themeMode = ThemeMode.DARK,
        language = AppLanguage.TR,
    ),
    metrics = AppSettings.MetricsSnapshot(
        totalBlockedSessions = 28,
        todayBlockedSessions = 6,
        youtubeBlocked = 14,
        instagramBlocked = 10,
        browserBlocked = 4,
        tiktokBlocked = 0,
    ),
    system = SystemStatusState(
        accessibilityState = AccessibilityBindingState.ACTIVE_BOUND,
        isNotificationGranted = true,
        isBatteryIgnored = true,
    ),
    oemProfile = DeviceOemHelper.getProfile("Android", "Device"),
    restrictedSettingsGuide = null,
)
