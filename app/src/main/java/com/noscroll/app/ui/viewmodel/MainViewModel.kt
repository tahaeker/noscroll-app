package com.noscroll.app.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noscroll.app.BuildConfig
import com.noscroll.app.data.AppLanguage
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.EmailDraft
import com.noscroll.app.data.FeedbackCategory
import com.noscroll.app.data.GmailReportBuilder
import com.noscroll.app.data.ThemeMode
import com.noscroll.app.data.usage.AppUsageItem
import com.noscroll.app.data.usage.ScreenTimeUiState
import com.noscroll.app.data.usage.UsageAccessChecker
import com.noscroll.app.data.usage.UsagePeriod
import com.noscroll.app.data.usage.UsageStatsRepository
import com.noscroll.app.service.AccessibilityBindingState
import com.noscroll.app.service.AccessibilityStatusChecker
import com.noscroll.app.service.ShortsBlockerService
import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.tile.NoScrollTileService
import com.noscroll.app.ui.DeviceOemHelper
import com.noscroll.app.ui.components.motion.ProtectionVisualState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SetupPromptMode {
    /** Zorunlu izin tamam; kurulum uyarısı gösterilmez. */
    NONE,

    /** İlk kez kurulum: erişilebilirlik servisi hiç açılmamış. */
    FIRST_TIME_SETUP,

    /** Daha önce kurulmuş ama bağ kopmuş/kapanmış (ör. MIUI servisi uyuttu). */
    RECONNECT,
}

data class SystemStatusState(
    val accessibilityState: AccessibilityBindingState = AccessibilityBindingState.NOT_ENABLED,
    val isNotificationGranted: Boolean = true,
    val isBatteryIgnored: Boolean = false,
    val hasCompletedSetupOnce: Boolean = false,
) {
    val isAccessibilityActive: Boolean
        get() = accessibilityState == AccessibilityBindingState.ACTIVE_BOUND

    val isAccessibilityNeedsRebind: Boolean
        get() = accessibilityState == AccessibilityBindingState.ENABLED_BUT_UNBOUND

    /** Korumanın çalışması için gereken TEK zorunlu koşul erişilebilirlik servisidir. */
    val isProtectionReady: Boolean
        get() = isAccessibilityActive

    /**
     * Ana ekranda / sekme noktasında dikkat çekilmesi gereken ZORUNLU bir durum var mı?
     * Opsiyonel güçlendirme (bildirim + pil) eksikliği buraya dahil DEĞİLDİR; bu, izinlerin
     * "kendi kendine deaktive oluyor" algısına yol açan asıl kök nedeni ortadan kaldırır.
     */
    val needsRequiredAttention: Boolean
        get() = accessibilityState != AccessibilityBindingState.ACTIVE_BOUND

    /** Opsiyonel güçlendirme (bildirim + pil) adımlarından kaçı eksik — yalnızca Cihaz sekmesinde bilgi amaçlı. */
    val optionalHardeningRemaining: Int
        get() = (if (isNotificationGranted) 0 else 1) + (if (isBatteryIgnored) 0 else 1)

    /** Kurulum uyarısının tonu: gösterme / ilk kurulum / (daha önce kurulmuşsa) yeniden bağlan. */
    val setupPromptMode: SetupPromptMode
        get() = when (accessibilityState) {
            AccessibilityBindingState.ACTIVE_BOUND -> SetupPromptMode.NONE
            AccessibilityBindingState.ENABLED_BUT_UNBOUND -> SetupPromptMode.RECONNECT
            AccessibilityBindingState.NOT_ENABLED ->
                if (hasCompletedSetupOnce) SetupPromptMode.RECONNECT else SetupPromptMode.FIRST_TIME_SETUP
        }

    val completedSteps: Int
        get() = (if (isAccessibilityActive) 1 else 0) +
                (if (isNotificationGranted) 1 else 0) +
                (if (isBatteryIgnored) 1 else 0)
}

data class MainUiState(
    val config: AppSettings.ConfigSnapshot,
    val metrics: AppSettings.MetricsSnapshot,
    val system: SystemStatusState,
    val oemProfile: DeviceOemHelper.OemProfile,
    val restrictedSettingsGuide: String?,
) {
    val visualState: ProtectionVisualState
        get() = when {
            system.isAccessibilityNeedsRebind -> ProtectionVisualState.PAUSED
            !system.isAccessibilityActive -> ProtectionVisualState.INACTIVE
            config.isPaused() -> ProtectionVisualState.PAUSED
            else -> ProtectionVisualState.ACTIVE
        }

    val enabledPlatformCount: Int
        get() = (if (config.youtubeEnabled) 1 else 0) +
                (if (config.instagramEnabled) 1 else 0) +
                (if (config.browserEnabled) 1 else 0) +
                (if (config.tiktokEnabled) 1 else 0)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val appSettings: AppSettings = AppSettings.getInstance(appContext)
    private val usageRepository: UsageStatsRepository = UsageStatsRepository(appContext)
    private val systemStatus = MutableStateFlow(readSystemStatus())

    // Ekran Süresi (UsageStats) bağımsız akışı — Koruma sekmesini gereksiz recompose etmez.
    private val usagePermissionFlow = MutableStateFlow(UsageAccessChecker.hasUsageAccess(appContext))
    private val isUsageLoadingFlow = MutableStateFlow(false)
    private val selectedUsagePeriodFlow = MutableStateFlow(UsagePeriod.TODAY)
    private val selectedWeekDayIndexFlow = MutableStateFlow<Int?>(null)
    private val usageBundleFlow = MutableStateFlow<UsageStatsRepository.LoadedUsageBundle?>(null)
    private var isScreenTimeTabVisible = false
    private var lastUsageRefreshMs = 0L
    private var usageLoadJob: Job? = null

    private data class UsageRawSnapshot(
        val hasPermission: Boolean,
        val isLoading: Boolean,
        val period: UsagePeriod,
        val selectedDayIndex: Int?,
        val bundle: UsageStatsRepository.LoadedUsageBundle?,
    )

    private val usageRawFlow = combine(
        usagePermissionFlow,
        isUsageLoadingFlow,
        selectedUsagePeriodFlow,
        selectedWeekDayIndexFlow,
        usageBundleFlow,
    ) { hasPerm, loading, period, dayIdx, bundle ->
        UsageRawSnapshot(
            hasPermission = hasPerm,
            isLoading = loading,
            period = period,
            selectedDayIndex = dayIdx,
            bundle = bundle,
        )
    }

    val screenTimeState: StateFlow<ScreenTimeUiState> = combine(
        usageRawFlow,
        appSettings.config,
        appSettings.metrics,
    ) { raw, cfg, met ->
        buildScreenTimeUiState(raw = raw, cfg = cfg, met = met)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ScreenTimeUiState(hasUsagePermission = usagePermissionFlow.value),
    )

    val uiState: StateFlow<MainUiState> = combine(
        appSettings.config,
        appSettings.metrics,
        systemStatus,
        ShortsBlockerService.isServiceBound,
    ) { cfg, met, sys, liveBound ->
        val resolvedA11y = if (liveBound) {
            AccessibilityBindingState.ACTIVE_BOUND
        } else {
            sys.accessibilityState
        }
        val isEnglish = cfg.language == AppLanguage.EN
        MainUiState(
            config = cfg,
            metrics = met,
            system = sys.copy(accessibilityState = resolvedA11y),
            oemProfile = DeviceOemHelper.getProfile(isEnglish = isEnglish),
            restrictedSettingsGuide = DeviceOemHelper.getRestrictedSettingsGuideIfNeeded(isEnglish = isEnglish),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = run {
            val initialCfg = appSettings.config.value
            val isEn = initialCfg.language == AppLanguage.EN
            MainUiState(
                config = initialCfg,
                metrics = appSettings.metrics.value,
                system = systemStatus.value,
                oemProfile = DeviceOemHelper.getProfile(isEnglish = isEn),
                restrictedSettingsGuide = DeviceOemHelper.getRestrictedSettingsGuideIfNeeded(isEnglish = isEn),
            )
        },
    )

    fun refreshSystemStatus() {
        appSettings.refreshDailyRolloverIfNeeded()
        systemStatus.value = readSystemStatus()
        NoScrollTileService.requestTileRefresh(appContext)

        val grantedNow = UsageAccessChecker.hasUsageAccess(appContext)
        val wasGranted = usagePermissionFlow.value
        usagePermissionFlow.value = grantedNow
        if (!grantedNow) {
            usageBundleFlow.value = null
            lastUsageRefreshMs = 0L
        } else if (!wasGranted || isScreenTimeTabVisible) {
            refreshScreenTime(force = true)
        } else {
            // Uygulamaya geri dönüldüğünde bir sonraki Ekran Süresi geçişinde taze veri okunsun
            lastUsageRefreshMs = 0L
        }
    }

    fun onScreenTimeVisibilityChanged(visible: Boolean) {
        isScreenTimeTabVisible = visible
        if (visible) {
            val granted = UsageAccessChecker.hasUsageAccess(appContext)
            usagePermissionFlow.value = granted
            if (granted) {
                refreshScreenTime(force = false)
            }
        }
    }

    fun selectUsagePeriod(period: UsagePeriod) {
        if (selectedUsagePeriodFlow.value == period) return
        selectedUsagePeriodFlow.value = period
        selectedWeekDayIndexFlow.value = null
    }

    fun toggleWeekDaySelection(dayIndex: Int) {
        selectedWeekDayIndexFlow.value = if (selectedWeekDayIndexFlow.value == dayIndex) null else dayIndex
    }

    fun refreshScreenTime(force: Boolean = false) {
        val granted = UsageAccessChecker.hasUsageAccess(appContext)
        usagePermissionFlow.value = granted
        if (!granted) {
            usageBundleFlow.value = null
            lastUsageRefreshMs = 0L
            return
        }
        val now = System.currentTimeMillis()
        if (!force && usageBundleFlow.value != null && (now - lastUsageRefreshMs) < USAGE_CACHE_TTL_MS) {
            return
        }
        usageLoadJob?.cancel()
        usageLoadJob = viewModelScope.launch {
            isUsageLoadingFlow.value = true
            try {
                val loaded = usageRepository.loadWeeklyUsage(nowMs = System.currentTimeMillis())
                usageBundleFlow.value = loaded
                lastUsageRefreshMs = System.currentTimeMillis()
            } finally {
                isUsageLoadingFlow.value = false
            }
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = usageRepository.loadAppIcon(packageName)

    fun getCachedAppIcon(packageName: String): ImageBitmap? = usageRepository.getCachedIcon(packageName)

    fun setPlatformEnabled(platformId: String, enabled: Boolean) {
        when (platformId) {
            "youtube" -> appSettings.isYouTubeEnabled = enabled
            "instagram" -> appSettings.isInstagramEnabled = enabled
            "browser" -> appSettings.isBrowserEnabled = enabled
            "tiktok" -> appSettings.isTikTokEnabled = enabled
        }
        NoScrollTileService.requestTileRefresh(appContext)
    }

    fun setThemeMode(mode: ThemeMode) {
        appSettings.themeMode = mode
    }

    fun setAppLanguage(language: AppLanguage) {
        appSettings.appLanguage = language
    }

    fun setHideNotification(hidden: Boolean) {
        appSettings.isPersistentNotificationHidden = hidden
    }

    fun resetAllMetrics() {
        appSettings.resetAllMetrics()
    }

    fun pauseForMinutes(minutes: Int) {
        appSettings.pauseForDuration(minutes * 60 * 1000L)
        NoScrollTileService.requestTileRefresh(appContext)
    }

    fun resumeProtection() {
        appSettings.resumeProtection()
        NoScrollTileService.requestTileRefresh(appContext)
    }

    fun buildStatsEmailDraft(): EmailDraft {
        val current = uiState.value
        return GmailReportBuilder.buildStatsReport(
            metrics = current.metrics,
            config = current.config,
            oemFamily = current.oemProfile.family,
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = BuildConfig.VERSION_NAME,
        )
    }

    fun buildFeedbackEmailDraft(
        category: FeedbackCategory,
        title: String,
        description: String,
        includeStats: Boolean,
    ): EmailDraft {
        val current = uiState.value
        return GmailReportBuilder.buildFeedbackReport(
            category = category,
            title = title,
            description = description,
            includeStats = includeStats,
            metrics = current.metrics,
            config = current.config,
            oemFamily = current.oemProfile.family,
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = BuildConfig.VERSION_NAME,
        )
    }

    private fun buildScreenTimeUiState(
        raw: UsageRawSnapshot,
        cfg: AppSettings.ConfigSnapshot,
        met: AppSettings.MetricsSnapshot,
    ): ScreenTimeUiState {
        if (!raw.hasPermission) {
            return ScreenTimeUiState(
                hasUsagePermission = false,
                isLoading = false,
                selectedPeriod = raw.period,
            )
        }

        val bundle = raw.bundle ?: return ScreenTimeUiState(
            hasUsagePermission = true,
            isLoading = raw.isLoading,
            selectedPeriod = raw.period,
        )

        val report = bundle.report
        val protectedMap = buildProtectedPlatformLookup(cfg, met)

        val validWeekDayIdx = raw.selectedDayIndex?.takeIf {
            raw.period == UsagePeriod.SEVEN_DAYS && it in report.days.indices
        }

        val (rawApps, heroDurationMs, totalLaunches) = when (raw.period) {
            UsagePeriod.TODAY -> {
                val day = report.today
                Triple(day?.apps.orEmpty(), day?.totalDurationMs ?: 0L, day?.totalLaunches ?: 0)
            }
            UsagePeriod.YESTERDAY -> {
                val day = report.yesterday
                Triple(day?.apps.orEmpty(), day?.totalDurationMs ?: 0L, day?.totalLaunches ?: 0)
            }
            UsagePeriod.SEVEN_DAYS -> {
                if (validWeekDayIdx != null) {
                    val day = report.days[validWeekDayIdx]
                    Triple(day.apps, day.totalDurationMs, day.totalLaunches)
                } else {
                    Triple(report.aggregatedAppsForWeek(), report.dailyAverageMs, report.weekTotalLaunches)
                }
            }
        }

        val shareDenominator = rawApps.sumOf { it.durationMs }.coerceAtLeast(1L)
        val items = rawApps.map { app ->
            val shareFraction = (app.durationMs.toFloat() / shareDenominator.toFloat()).coerceIn(0f, 1f)
            val sharePercent = ((app.durationMs * 100.0) / shareDenominator.toDouble())
                .roundToInt()
                .coerceIn(0, 100)
            val protection = protectedMap[app.packageName]
            AppUsageItem(
                packageName = app.packageName,
                appName = bundle.appLabels[app.packageName] ?: fallbackPackageTitle(app.packageName),
                durationMs = app.durationMs,
                shareFraction = shareFraction,
                sharePercent = sharePercent,
                launchCount = app.launchCount,
                protectedPlatformId = protection?.first,
                protectedBlockedCount = protection?.second ?: 0L,
            )
        }

        return ScreenTimeUiState(
            hasUsagePermission = true,
            isLoading = raw.isLoading,
            selectedPeriod = raw.period,
            selectedDayIndexInWeek = validWeekDayIdx,
            report = report,
            displayApps = items,
            heroDurationMs = heroDurationMs,
            totalLaunches = totalLaunches,
            deltaVsYesterdayMs = report.deltaVsYesterdayMs,
            dailyAverageMs = report.dailyAverageMs,
            weekTotalMs = report.weekTotalMs,
        )
    }

    private fun buildProtectedPlatformLookup(
        cfg: AppSettings.ConfigSnapshot,
        met: AppSettings.MetricsSnapshot,
    ): Map<String, Pair<String, Long>> {
        val map = HashMap<String, Pair<String, Long>>()
        if (cfg.youtubeEnabled) {
            map[RuleEngine.getYouTubeRules().packageName] = "youtube" to met.youtubeBlocked
        }
        if (cfg.instagramEnabled) {
            map[RuleEngine.getInstagramRules().packageName] = "instagram" to met.instagramBlocked
        }
        if (cfg.browserEnabled) {
            for (pkg in RuleEngine.getBrowserRules().browserPackages) {
                map[pkg] = "browser" to met.browserBlocked
            }
        }
        if (cfg.tiktokEnabled) {
            for (pkg in RuleEngine.getTikTokRules().packageNames) {
                map[pkg] = "tiktok" to met.tiktokBlocked
            }
        }
        return map
    }

    private fun fallbackPackageTitle(packageName: String): String {
        val last = packageName.substringAfterLast('.')
        return last.replaceFirstChar { it.uppercase() }.ifEmpty { packageName }
    }

    companion object {
        private const val USAGE_CACHE_TTL_MS = 15_000L
    }

    private fun readSystemStatus(): SystemStatusState {
        val a11yState = AccessibilityStatusChecker.check(appContext)
        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryIgnored = powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false

        return SystemStatusState(
            accessibilityState = a11yState,
            isNotificationGranted = notificationGranted,
            isBatteryIgnored = batteryIgnored,
            hasCompletedSetupOnce = appSettings.isOnboardingCompleted,
        )
    }
}
