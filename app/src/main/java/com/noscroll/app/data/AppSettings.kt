package com.noscroll.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val key: String) {
    TR("tr"),
    EN("en");

    companion object {
        fun defaultForDevice(): AppLanguage {
            return if (Locale.getDefault().language.equals("tr", ignoreCase = true)) TR else EN
        }

        fun fromKey(key: String?): AppLanguage =
            entries.firstOrNull { it.key == key } ?: defaultForDevice()
    }
}

/**
 * Tek Süreçli (Single-Process) ve %100 Yerel Ayarlar & Odak Metrikleri Deposu.
 */
class AppSettings private constructor(private val context: Context) {

    data class MetricsSnapshot(
        val totalBlockedSessions: Long,
        val todayBlockedSessions: Long,
        val youtubeBlocked: Long,
        val instagramBlocked: Long,
        val browserBlocked: Long,
        val tiktokBlocked: Long,
    )

    data class ConfigSnapshot(
        val youtubeEnabled: Boolean,
        val instagramEnabled: Boolean,
        val browserEnabled: Boolean,
        val tiktokEnabled: Boolean,
        val pausedUntilTimestamp: Long,
        val themeMode: ThemeMode = ThemeMode.SYSTEM,
        val language: AppLanguage = AppLanguage.TR,
        val hidePersistentNotification: Boolean = false,
    ) {
        fun isPaused(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs < pausedUntilTimestamp
    }

    fun interface Listener {
        fun onSettingsOrMetricsChanged(configChanged: Boolean, metricsChanged: Boolean)
    }

    companion object {
        private const val PREFS_NAME = "noscroll_app_prefs"

        const val KEY_YOUTUBE_ENABLED = "pref_youtube_enabled"
        const val KEY_INSTAGRAM_ENABLED = "pref_instagram_enabled"
        const val KEY_BROWSER_ENABLED = "pref_browser_enabled"
        const val KEY_TIKTOK_ENABLED = "pref_tiktok_enabled"
        const val KEY_PAUSED_UNTIL_TIMESTAMP = "pref_paused_until_timestamp"
        const val KEY_THEME_MODE = "pref_theme_mode"
        const val KEY_APP_LANGUAGE = "pref_app_language"
        const val KEY_HIDE_PERSISTENT_NOTIFICATION = "pref_hide_persistent_notification"
        const val KEY_BLOCKED_COUNT = "metric_blocked_count"
        const val KEY_TODAY_DATE_KEY = "metric_today_date_key"
        const val KEY_TODAY_BLOCKED_COUNT = "metric_today_blocked_count"
        const val KEY_BLOCKED_YOUTUBE = "metric_blocked_youtube"
        const val KEY_BLOCKED_INSTAGRAM = "metric_blocked_instagram"
        const val KEY_BLOCKED_BROWSER = "metric_blocked_browser"
        const val KEY_BLOCKED_TIKTOK = "metric_blocked_tiktok"
        const val KEY_ONBOARDING_COMPLETED = "pref_onboarding_completed"

        @Volatile
        private var instance: AppSettings? = null

        fun getInstance(context: Context): AppSettings {
            return instance ?: synchronized(this) {
                instance ?: AppSettings(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val listeners = CopyOnWriteArraySet<Listener>()

    private val _config = MutableStateFlow(readConfigFromPrefs())
    val config: StateFlow<ConfigSnapshot> = _config.asStateFlow()

    private val _metrics = MutableStateFlow(readMetricsFromPrefs())
    val metrics: StateFlow<MetricsSnapshot> = _metrics.asStateFlow()

    private val _youtubeEnabled = MutableStateFlow(_config.value.youtubeEnabled)
    val youtubeEnabled: StateFlow<Boolean> = _youtubeEnabled.asStateFlow()

    private val _instagramEnabled = MutableStateFlow(_config.value.instagramEnabled)
    val instagramEnabled: StateFlow<Boolean> = _instagramEnabled.asStateFlow()

    private val _browserEnabled = MutableStateFlow(_config.value.browserEnabled)
    val browserEnabled: StateFlow<Boolean> = _browserEnabled.asStateFlow()

    private val _tiktokEnabled = MutableStateFlow(_config.value.tiktokEnabled)
    val tiktokEnabled: StateFlow<Boolean> = _tiktokEnabled.asStateFlow()

    private val _blockedCount = MutableStateFlow(_metrics.value.totalBlockedSessions)
    val blockedCount: StateFlow<Long> = _blockedCount.asStateFlow()

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    var isYouTubeEnabled: Boolean
        get() = _config.value.youtubeEnabled
        set(value) {
            if (_config.value.youtubeEnabled == value) return
            prefs.edit().putBoolean(KEY_YOUTUBE_ENABLED, value).apply()
            _youtubeEnabled.value = value
            publishConfigChanged()
        }

    var isInstagramEnabled: Boolean
        get() = _config.value.instagramEnabled
        set(value) {
            if (_config.value.instagramEnabled == value) return
            prefs.edit().putBoolean(KEY_INSTAGRAM_ENABLED, value).apply()
            _instagramEnabled.value = value
            publishConfigChanged()
        }

    var isBrowserEnabled: Boolean
        get() = _config.value.browserEnabled
        set(value) {
            if (_config.value.browserEnabled == value) return
            prefs.edit().putBoolean(KEY_BROWSER_ENABLED, value).apply()
            _browserEnabled.value = value
            publishConfigChanged()
        }

    var isTikTokEnabled: Boolean
        get() = _config.value.tiktokEnabled
        set(value) {
            if (_config.value.tiktokEnabled == value) return
            prefs.edit().putBoolean(KEY_TIKTOK_ENABLED, value).apply()
            _tiktokEnabled.value = value
            publishConfigChanged()
        }

    var themeMode: ThemeMode
        get() = _config.value.themeMode
        set(value) {
            if (_config.value.themeMode == value) return
            prefs.edit().putString(KEY_THEME_MODE, value.key).apply()
            publishConfigChanged()
        }

    var appLanguage: AppLanguage
        get() = _config.value.language
        set(value) {
            if (_config.value.language == value) return
            prefs.edit().putString(KEY_APP_LANGUAGE, value.key).apply()
            publishConfigChanged()
        }

    /**
     * Kalıcı ön plan bildirimi kullanıcı tarafından gizlendi mi?
     * Açıkken servis foreground bırakılır (bildirim tamamen kaldırılır); MIUI gibi agresif
     * cihazlarda servisin öldürülme riski artabilir.
     */
    var isPersistentNotificationHidden: Boolean
        get() = _config.value.hidePersistentNotification
        set(value) {
            if (_config.value.hidePersistentNotification == value) return
            prefs.edit().putBoolean(KEY_HIDE_PERSISTENT_NOTIFICATION, value).apply()
            publishConfigChanged()
        }

    var pausedUntilTimestamp: Long
        get() = _config.value.pausedUntilTimestamp
        set(value) {
            prefs.edit().putLong(KEY_PAUSED_UNTIL_TIMESTAMP, value).apply()
            publishConfigChanged()
        }

    val isPaused: Boolean
        get() = _config.value.isPaused()

    fun pauseForDuration(durationMs: Long) {
        pausedUntilTimestamp = System.currentTimeMillis() + durationMs
    }

    fun resumeProtection() {
        pausedUntilTimestamp = 0L
    }

    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()
        }

    fun isPlatformEnabled(platformId: String): Boolean {
        val snap = _config.value
        return when (platformId) {
            "youtube" -> snap.youtubeEnabled
            "instagram" -> snap.instagramEnabled
            "browser" -> snap.browserEnabled
            "tiktok" -> snap.tiktokEnabled
            else -> true
        }
    }

    fun getBlockedScrollCount(): Long = _metrics.value.totalBlockedSessions

    fun getTodayBlockedCount(): Long {
        refreshDailyRolloverIfNeeded()
        return _metrics.value.todayBlockedSessions
    }

    @Synchronized
    fun recordBlockedSession(platformId: String): MetricsSnapshot {
        val todayKey = currentDateKey()
        val storedDateKey = prefs.getInt(KEY_TODAY_DATE_KEY, 0)
        val currentToday = if (storedDateKey == todayKey) {
            prefs.getLong(KEY_TODAY_BLOCKED_COUNT, 0L)
        } else {
            0L
        }

        val newTotal = prefs.getLong(KEY_BLOCKED_COUNT, 0L) + 1L
        val newToday = currentToday + 1L
        val platformKey = when (platformId) {
            "youtube" -> KEY_BLOCKED_YOUTUBE
            "instagram" -> KEY_BLOCKED_INSTAGRAM
            "browser" -> KEY_BLOCKED_BROWSER
            "tiktok" -> KEY_BLOCKED_TIKTOK
            else -> null
        }

        val editor = prefs.edit()
            .putLong(KEY_BLOCKED_COUNT, newTotal)
            .putInt(KEY_TODAY_DATE_KEY, todayKey)
            .putLong(KEY_TODAY_BLOCKED_COUNT, newToday)

        if (platformKey != null) {
            val newPlatformCount = prefs.getLong(platformKey, 0L) + 1L
            editor.putLong(platformKey, newPlatformCount)
        }
        editor.apply()

        val updated = readMetricsFromPrefs(todayKey)
        _metrics.value = updated
        _blockedCount.value = updated.totalBlockedSessions
        notifyListeners(configChanged = false, metricsChanged = true)
        return updated
    }

    /**
     * Kullanıcı onayı ile tüm odak sayaçlarını sıfırlar.
     */
    @Synchronized
    fun resetAllMetrics(): MetricsSnapshot {
        val todayKey = currentDateKey()
        prefs.edit()
            .putLong(KEY_BLOCKED_COUNT, 0L)
            .putInt(KEY_TODAY_DATE_KEY, todayKey)
            .putLong(KEY_TODAY_BLOCKED_COUNT, 0L)
            .putLong(KEY_BLOCKED_YOUTUBE, 0L)
            .putLong(KEY_BLOCKED_INSTAGRAM, 0L)
            .putLong(KEY_BLOCKED_BROWSER, 0L)
            .putLong(KEY_BLOCKED_TIKTOK, 0L)
            .apply()

        val cleared = MetricsSnapshot(0L, 0L, 0L, 0L, 0L, 0L)
        _metrics.value = cleared
        _blockedCount.value = 0L
        notifyListeners(configChanged = false, metricsChanged = true)
        return cleared
    }

    @Synchronized
    fun refreshDailyRolloverIfNeeded() {
        val todayKey = currentDateKey()
        val storedDateKey = prefs.getInt(KEY_TODAY_DATE_KEY, 0)
        if (storedDateKey != todayKey && _metrics.value.todayBlockedSessions != 0L) {
            prefs.edit()
                .putInt(KEY_TODAY_DATE_KEY, todayKey)
                .putLong(KEY_TODAY_BLOCKED_COUNT, 0L)
                .apply()
            _metrics.value = readMetricsFromPrefs(todayKey)
        }
    }

    private fun readConfigFromPrefs(): ConfigSnapshot {
        return ConfigSnapshot(
            youtubeEnabled = prefs.getBoolean(KEY_YOUTUBE_ENABLED, true),
            instagramEnabled = prefs.getBoolean(KEY_INSTAGRAM_ENABLED, true),
            browserEnabled = prefs.getBoolean(KEY_BROWSER_ENABLED, true),
            tiktokEnabled = prefs.getBoolean(KEY_TIKTOK_ENABLED, true),
            pausedUntilTimestamp = prefs.getLong(KEY_PAUSED_UNTIL_TIMESTAMP, 0L),
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
            language = AppLanguage.fromKey(prefs.getString(KEY_APP_LANGUAGE, null)),
            hidePersistentNotification = prefs.getBoolean(KEY_HIDE_PERSISTENT_NOTIFICATION, false),
        )
    }

    private fun readMetricsFromPrefs(todayKey: Int = currentDateKey()): MetricsSnapshot {
        val storedDateKey = prefs.getInt(KEY_TODAY_DATE_KEY, 0)
        val todayCount = if (storedDateKey == todayKey) {
            prefs.getLong(KEY_TODAY_BLOCKED_COUNT, 0L)
        } else {
            0L
        }
        return MetricsSnapshot(
            totalBlockedSessions = prefs.getLong(KEY_BLOCKED_COUNT, 0L),
            todayBlockedSessions = todayCount,
            youtubeBlocked = prefs.getLong(KEY_BLOCKED_YOUTUBE, 0L),
            instagramBlocked = prefs.getLong(KEY_BLOCKED_INSTAGRAM, 0L),
            browserBlocked = prefs.getLong(KEY_BLOCKED_BROWSER, 0L),
            tiktokBlocked = prefs.getLong(KEY_BLOCKED_TIKTOK, 0L),
        )
    }

    private fun publishConfigChanged() {
        _config.value = readConfigFromPrefs()
        notifyListeners(configChanged = true, metricsChanged = false)
    }

    private fun notifyListeners(configChanged: Boolean, metricsChanged: Boolean) {
        for (listener in listeners) {
            try {
                listener.onSettingsOrMetricsChanged(configChanged, metricsChanged)
            } catch (_: Exception) {
            }
        }
        try {
            com.noscroll.app.ui.widget.NoScrollWidgetProvider.requestUpdate(context)
        } catch (_: Exception) {
        }
    }

    private fun currentDateKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
    }
}
