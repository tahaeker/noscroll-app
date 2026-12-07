package com.noscroll.app.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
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
import com.noscroll.app.service.AccessibilityBindingState
import com.noscroll.app.service.AccessibilityStatusChecker
import com.noscroll.app.service.ShortsBlockerService
import com.noscroll.app.service.tile.NoScrollTileService
import com.noscroll.app.ui.DeviceOemHelper
import com.noscroll.app.ui.components.motion.ProtectionVisualState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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
    private val systemStatus = MutableStateFlow(readSystemStatus())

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
    }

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
