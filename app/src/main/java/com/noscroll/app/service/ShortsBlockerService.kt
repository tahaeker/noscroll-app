package com.noscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.noscroll.app.data.AppSettings
import com.noscroll.app.service.core.BlockingStateMachine
import com.noscroll.app.service.core.IPlatformDetector
import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.detector.BrowserDetector
import com.noscroll.app.service.detector.InstagramDetector
import com.noscroll.app.service.detector.TikTokDetector
import com.noscroll.app.service.detector.YouTubeDetector
import com.noscroll.app.service.diagnostics.DiagnosticsRecorder
import com.noscroll.app.service.notification.ServiceNotificationManager
import com.noscroll.app.service.util.useAndRecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * YouTube, Instagram, Tarayıcılar ve TikTok'ta dikey kısa video (Shorts/Reels)
 * akışlarını tespit edip engelleyen merkezi Erişilebilirlik Servisi.
 *
 * Mimari Özellikler:
 * - Tek Süreç (Single-Process) uyumlu anlık AppSettings senkronizasyonu.
 * - Dinamik serviceInfo.packageNames ile yalnızca aktif hedef uygulamaları OS seviyesinde dinler.
 * - BlockingStateMachine ile normal gönderi kaydırma debounce + 4-tık yarış çözümü + 15sn oturum tekilleştirme.
 * - Kök seviye try/catch hata izolasyonu ile servisin kendiliğinden çöküp kapanmasını önler.
 */
class ShortsBlockerService : AccessibilityService() {

    companion object {
        private const val TAG = "ShortsBlockerService"

        // Android'de boş/null packageNames "TÜM UYGULAMALAR" anlamına gelir.
        // Mola veya tüm platformlar kapalıyken bu sentinel paket verilerek OS seviyesinde sıfır uyanma sağlanır.
        private const val PAUSED_SENTINEL_PACKAGE = "com.noscroll.app.paused.sentinel"
        private const val EVENT_NOTIFICATION_TIMEOUT_MS = 100L

        private val _isServiceBound = MutableStateFlow(false)
        val isServiceBound: StateFlow<Boolean> = _isServiceBound.asStateFlow()
    }

    private val detectors: List<IPlatformDetector> = listOf(
        YouTubeDetector(),
        InstagramDetector(),
        BrowserDetector(),
        TikTokDetector(),
    )

    private val stateMachine = BlockingStateMachine()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resumeFilterRunnable = Runnable {
        refreshServicePackageFilter()
    }

    private lateinit var appSettings: AppSettings
    private var isConnected = false

    private val settingsListener = AppSettings.Listener { configChanged, _ ->
        if (configChanged) {
            mainHandler.post {
                stateMachine.resetScreenState()
                refreshServicePackageFilter()
                applyNotificationPreference()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            RuleEngine.init(this)
            appSettings = AppSettings.getInstance(this)
            appSettings.addListener(settingsListener)
            applyNotificationPreference()
        } catch (e: Exception) {
            Log.e(TAG, "onCreate sırasında kurtarılabilir hata", e)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
        _isServiceBound.value = true
        try {
            RuleEngine.init(this)
            if (!::appSettings.isInitialized) {
                appSettings = AppSettings.getInstance(this)
                appSettings.addListener(settingsListener)
            }
            refreshServicePackageFilter()
            if (::appSettings.isInitialized) {
                // Servis sisteme başarıyla bağlandı: kurulum en az bir kez tamamlanmış sayılır.
                // Böylece sonraki geçici kopmalar "hiç izin vermemişsin" paniği yerine
                // sakin "yeniden bağlan" tonuyla gösterilir.
                appSettings.isOnboardingCompleted = true
            }
            Log.i(TAG, "ShortsBlockerService bağlandı ve dinamik paket filtresi uygulandı.")
        } catch (e: Exception) {
            Log.e(TAG, "onServiceConnected sırasında hata", e)
        }
    }

    /**
     * Yalnızca kullanıcının aktif ettiği platform paketlerini Android OS'a bildirir.
     * Diğer uygulamalar (WhatsApp, Banka, Oyun vb.) bu servisi hiç uyandırmaz.
     */
    private fun refreshServicePackageFilter() {
        if (!isConnected) return
        try {
            mainHandler.removeCallbacks(resumeFilterRunnable)

            val nowWallMs = System.currentTimeMillis()
            val pausedUntil = appSettings.pausedUntilTimestamp
            val isPaused = nowWallMs < pausedUntil

            val activePackages: Array<String> = if (isPaused) {
                // Mola bittiğinde paket filtresini otomatik geri yükle
                val remainingMs = (pausedUntil - nowWallMs).coerceAtLeast(1000L)
                mainHandler.postDelayed(resumeFilterRunnable, remainingMs + 250L)
                arrayOf(PAUSED_SENTINEL_PACKAGE)
            } else {
                val enabledPkgs = LinkedHashSet<String>()
                for (detector in detectors) {
                    if (appSettings.isPlatformEnabled(detector.platformId)) {
                        enabledPkgs.addAll(detector.monitoredPackages())
                    }
                }
                if (enabledPkgs.isEmpty()) {
                    arrayOf(PAUSED_SENTINEL_PACKAGE)
                } else {
                    enabledPkgs.toTypedArray()
                }
            }

            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                    AccessibilityEvent.TYPE_VIEW_SCROLLED or
                    AccessibilityEvent.TYPE_VIEW_SELECTED or
                    AccessibilityEvent.TYPE_VIEW_CLICKED or
                    AccessibilityEvent.TYPE_WINDOWS_CHANGED
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = info.flags or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
            info.packageNames = activePackages
            info.notificationTimeout = EVENT_NOTIFICATION_TIMEOUT_MS
            serviceInfo = info

            Log.d(TAG, "Dinamik OS paket filtresi güncellendi (${activePackages.size} paket): ${activePackages.joinToString()}")
        } catch (e: Exception) {
            Log.w(TAG, "Dinamik paket filtresi güncellenemedi: ${e.message}")
        }
    }

    @Suppress("DEPRECATION")
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        try {
            if (!::appSettings.isInitialized) {
                appSettings = AppSettings.getInstance(this)
            }

            // 1. Geçici Duraklatma Kontrolü
            if (appSettings.isPaused) {
                return
            }

            val eventPackageName = event.packageName?.toString() ?: ""
            val isWindowsChanged = event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED

            // 2. Hedef Paket Belirleme
            val targetPackage = when {
                eventPackageName.isNotEmpty() && detectors.any { it.canHandle(eventPackageName) } -> eventPackageName
                isWindowsChanged -> {
                    val activePkg = rootInActiveWindow?.useAndRecycle { it.packageName?.toString() }
                    when {
                        activePkg != null && detectors.any { it.canHandle(activePkg) } -> activePkg
                        else -> findTargetPackageFromWindows()
                    }
                }
                else -> ""
            }

            if (targetPackage.isEmpty()) {
                return
            }

            // 3. Platform Feature Toggle Kontrolü
            val detector = detectors.firstOrNull { it.canHandle(targetPackage) } ?: return
            if (!appSettings.isPlatformEnabled(detector.platformId)) {
                DiagnosticsRecorder.onPlatformDisabled(detector.platformId)
                return
            }

            // 4. Split-Screen Odak Koruması
            if (!isTargetPackageFocused(targetPackage)) {
                stateMachine.resetScreenState()
                return
            }

            // 5. Olay Önceliği ve Durum Makinesi (Debounce + 4-Tık Yarış Koruması)
            val priority = mapEventPriority(event.eventType) ?: return
            val nowUptimeMs = SystemClock.uptimeMillis()

            if (!stateMachine.shouldEvaluate(targetPackage, priority, nowUptimeMs)) {
                DiagnosticsRecorder.onDebounced(targetPackage, stateMachine.currentState.name)
                return
            }

            // Debug-only tanı kaydı (Release'de tamamen no-op)
            DiagnosticsRecorder.onEventReceived(event, targetPackage, this)

            // 6. Dedektör Değerlendirmesi
            val startTime = SystemClock.uptimeMillis()
            val detectionOutcome = detector.processEvent(event, this)
            val endTime = SystemClock.uptimeMillis()
            val durationMs = endTime - startTime

            val fsmOutcome = stateMachine.onEvaluationResult(
                packageName = targetPackage,
                platformId = detector.platformId,
                shortDetected = detectionOutcome.shortDetected,
                actionExecuted = detectionOutcome.actionExecuted,
                nowMs = endTime,
            )

            if (fsmOutcome.shouldIncrementMetric) {
                appSettings.recordBlockedSession(detector.platformId)
            }

            DiagnosticsRecorder.onActionEvaluated(
                targetPackage = targetPackage,
                detectorId = detector.platformId,
                shortDetected = detectionOutcome.shortDetected,
                actionExecuted = detectionOutcome.actionExecuted,
                metricIncremented = fsmOutcome.shouldIncrementMetric,
                durationMs = durationMs,
            )
        } catch (e: Exception) {
            // Hiçbir beklenmeyen OEM/Node hatası servisi çökertip erişilebilirliği kapatmamalı
            Log.w(TAG, "onAccessibilityEvent güvenli şekilde kurtarıldı: ${e.message}")
        }
    }

    private fun mapEventPriority(eventType: Int): BlockingStateMachine.EventPriority? {
        return when (eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SELECTED,
            AccessibilityEvent.TYPE_VIEW_CLICKED -> BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> BlockingStateMachine.EventPriority.CONTENT_UPDATE
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> BlockingStateMachine.EventPriority.SCROLL
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun isTargetPackageFocused(targetPackage: String): Boolean {
        if (targetPackage.isEmpty()) return false

        val windowList = try { windows } catch (_: Exception) { null }
        if (!windowList.isNullOrEmpty()) {
            val focusedAppWindow = windowList.firstOrNull {
                it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused
            }
            if (focusedAppWindow != null) {
                val root = try { focusedAppWindow.root } catch (_: Exception) { null }
                if (root != null) {
                    val pkg = root.packageName?.toString() ?: ""
                    root.recycle()
                    return pkg == targetPackage
                }
            }
        }

        val activeRoot = try { rootInActiveWindow } catch (_: Exception) { null }
        if (activeRoot != null) {
            val pkg = activeRoot.packageName?.toString() ?: ""
            activeRoot.recycle()
            if (pkg.isNotEmpty()) {
                return pkg == targetPackage
            }
        }

        return true
    }

    @Suppress("DEPRECATION")
    private fun findTargetPackageFromWindows(): String {
        val windowList = try { windows } catch (_: Exception) { null } ?: return ""
        for (window in windowList) {
            if (window.type == AccessibilityWindowInfo.TYPE_APPLICATION && (window.isFocused || window.isActive)) {
                val root = try { window.root } catch (_: Exception) { null }
                if (root != null) {
                    val pkg = root.packageName?.toString() ?: ""
                    root.recycle()
                    if (detectors.any { it.canHandle(pkg) }) {
                        return pkg
                    }
                }
            }
        }
        return ""
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        try {
            applyNotificationPreference()
        } catch (e: Exception) {
            Log.w(TAG, "onTaskRemoved FGS uyarısı: ${e.message}")
        }
    }

    /**
     * Kullanıcının kalıcı bildirim tercihine göre foreground bildirimini uygular veya kaldırır.
     * Hiçbir koşulda servisi çökertmemeli; hata durumunda servis standart bağ ile devam eder.
     */
    private fun applyNotificationPreference() {
        val hidden = if (::appSettings.isInitialized) appSettings.isPersistentNotificationHidden else false
        ServiceNotificationManager.startForegroundProtection(this, hidden)
    }

    override fun onInterrupt() {
        Log.w(TAG, "ShortsBlockerService kesintiye uğratıldı.")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isConnected = false
        _isServiceBound.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        isConnected = false
        _isServiceBound.value = false
        mainHandler.removeCallbacksAndMessages(null)
        try {
            if (::appSettings.isInitialized) {
                appSettings.removeListener(settingsListener)
            }
        } catch (_: Exception) {
        }
        Log.i(TAG, "ShortsBlockerService durduruldu.")
    }
}
