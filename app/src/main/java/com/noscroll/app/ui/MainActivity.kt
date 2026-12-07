package com.noscroll.app.ui

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noscroll.app.R
import com.noscroll.app.data.FeedbackCategory
import com.noscroll.app.data.ThemeMode
import com.noscroll.app.service.AccessibilityBindingState
import com.noscroll.app.service.AccessibilityStatusChecker
import com.noscroll.app.ui.screens.MainScreenActions
import com.noscroll.app.ui.screens.NoScrollAppRoot
import com.noscroll.app.ui.theme.NoScrollTheme
import com.noscroll.app.ui.viewmodel.MainViewModel

/**
 * NoScroll ana giriş ekranı — %100 Jetpack Compose + Material 3 + MVVM.
 * Canlı Tema (Sistem/Koyu/Açık), Canlı Dil (TR/EN) ve AccessibilityManager dinleyicisi içerir.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var accessibilityManager: AccessibilityManager? = null
    private val accessibilityStateListener = AccessibilityManager.AccessibilityStateChangeListener {
        viewModel.refreshSystemStatus()
    }

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        viewModel.refreshSystemStatus()
        if (!isGranted) {
            Log.w(TAG, "POST_NOTIFICATIONS izni verilmedi.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        accessibilityManager = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        checkAndRequestNotificationPermission()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val screenTimeState by viewModel.screenTimeState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.config.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose { }
            }

            NoScrollTheme(darkTheme = useDarkTheme) {
                NoScrollAppRoot(
                    uiState = uiState,
                    screenTimeState = screenTimeState,
                    actions = MainScreenActions(
                        onOpenAccessibility = ::openAccessibilitySettingsSmart,
                        onOpenAppInfoForRestricted = {
                            DeviceOemHelper.openAppDetailsSettings(this)
                        },
                        onRequestNotification = ::requestNotificationPermissionManually,
                        onRequestBatteryIgnore = ::requestIgnoreBatteryOptimizations,
                        onOpenOemSettings = ::openOemSettings,
                        onTogglePlatform = viewModel::setPlatformEnabled,
                        onPauseForMinutes = { mins ->
                            viewModel.pauseForMinutes(mins)
                            val msg = if (uiState.config.language.key == "en") {
                                "Paused for $mins minutes."
                            } else {
                                "Koruma $mins dakika duraklatıldı."
                            }
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        },
                        onResumeProtection = {
                            viewModel.resumeProtection()
                            val msg = if (uiState.config.language.key == "en") {
                                "Protection resumed."
                            } else {
                                "Koruma yeniden aktif."
                            }
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        },
                        onSelectLanguage = viewModel::setAppLanguage,
                        onSelectTheme = viewModel::setThemeMode,
                        onToggleHideNotification = viewModel::setHideNotification,
                        onResetAllMetrics = {
                            viewModel.resetAllMetrics()
                            val msg = if (uiState.config.language.key == "en") {
                                "Counters reset."
                            } else {
                                "Sayaçlar sıfırlandı."
                            }
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        },
                        onExportStatsToGmail = ::sendStatsReportToGmail,
                        onSendFeedbackToGmail = ::sendFeedbackToGmail,
                        onOpenUsageAccess = ::openUsageAccessSettingsSmart,
                        onScreenTimeVisibilityChanged = viewModel::onScreenTimeVisibilityChanged,
                        onSelectUsagePeriod = viewModel::selectUsagePeriod,
                        onToggleWeekDaySelection = viewModel::toggleWeekDaySelection,
                        onRefreshScreenTime = { viewModel.refreshScreenTime(force = true) },
                        onLoadAppIcon = viewModel::loadAppIcon,
                        getCachedAppIcon = viewModel::getCachedAppIcon,
                    ),
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            accessibilityManager?.addAccessibilityStateChangeListener(accessibilityStateListener)
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    override fun onStop() {
        super.onStop()
        try {
            accessibilityManager?.removeAccessibilityStateChangeListener(accessibilityStateListener)
        } catch (_: Exception) {
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun requestNotificationPermissionManually() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Toast.makeText(this, "Bu Android sürümünde bildirim izni otomatik aktiftir.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAccessibilitySettingsSmart() {
        val isEn = viewModel.uiState.value.config.language.key == "en"
        val profile = DeviceOemHelper.getProfile(isEnglish = isEn)
        val prefix = if (isEn) "Menu path: " else "Hedef yol: "
        Toast.makeText(this, "$prefix${profile.accessibilityMenuPath}", Toast.LENGTH_LONG).show()
        DeviceOemHelper.openAccessibilityForNoScroll(this)
    }

    private fun openUsageAccessSettingsSmart() {
        DeviceOemHelper.openUsageAccessSettings(this)
    }

    private fun requestIgnoreBatteryOptimizations() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnored = powerManager?.isIgnoringBatteryOptimizations(packageName) ?: false
        if (isIgnored) {
            Toast.makeText(this, R.string.battery_status_active, Toast.LENGTH_SHORT).show()
            DeviceOemHelper.openAppDetailsSettings(this)
            return
        }

        var requested = false
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                },
            )
            requested = true
        } catch (e: Exception) {
            Log.w(TAG, "ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS açılamadı", e)
        }

        if (!requested) {
            try {
                startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                )
            } catch (_: Exception) {
                DeviceOemHelper.openAppDetailsSettings(this)
            }
        }
    }

    private fun openOemSettings() {
        val isEn = viewModel.uiState.value.config.language.key == "en"
        val profile = DeviceOemHelper.getProfile(isEnglish = isEn)
        Toast.makeText(this, profile.secondaryGuideHint, Toast.LENGTH_LONG).show()
        if (!DeviceOemHelper.openOemBackgroundSettings(this)) {
            Toast.makeText(this, R.string.error_cannot_open_settings, Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendStatsReportToGmail() {
        val draft = viewModel.buildStatsEmailDraft()
        if (!GmailLauncher.openDraftInGmail(this, draft)) {
            Toast.makeText(this, "Cihazda e-posta uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendFeedbackToGmail(
        category: FeedbackCategory,
        title: String,
        description: String,
        includeStats: Boolean,
    ) {
        if (title.isBlank() && description.isBlank()) {
            Toast.makeText(this, "Lütfen kısa bir başlık veya açıklama yazın.", Toast.LENGTH_SHORT).show()
            return
        }
        val draft = viewModel.buildFeedbackEmailDraft(category, title, description, includeStats)
        if (!GmailLauncher.openDraftInGmail(this, draft)) {
            Toast.makeText(this, "Cihazda e-posta uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val TAG = "MainActivity"

        fun isAccessibilityServiceEnabled(
            context: Context,
            @Suppress("UNUSED_PARAMETER") serviceClass: Class<out AccessibilityService>,
        ): Boolean {
            return AccessibilityStatusChecker.check(context) == AccessibilityBindingState.ACTIVE_BOUND
        }
    }
}
