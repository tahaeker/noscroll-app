package com.noscroll.app.data

/**
 * Engellenen kısa video oturumları için gerçekçi kurtarılan odak zamanı hesaplayıcısı.
 * Varsayılan: Oturum başına 30 saniye (oturumlar 15 sn penceresiyle tekilleştirilir).
 */
object MetricsFormatter {

    const val DEFAULT_SECONDS_PER_SESSION = 30L

    fun calculateSavedSeconds(
        blockedSessions: Long,
        secondsPerSession: Long = DEFAULT_SECONDS_PER_SESSION,
    ): Long {
        if (blockedSessions <= 0L || secondsPerSession <= 0L) return 0L
        return blockedSessions * secondsPerSession
    }

    fun formatSavedTime(
        blockedSessions: Long,
        secondsPerSession: Long = DEFAULT_SECONDS_PER_SESSION,
        isEnglish: Boolean = false,
    ): String {
        val totalSeconds = calculateSavedSeconds(blockedSessions, secondsPerSession)
        if (totalSeconds <= 0L) return if (isEnglish) "0m" else "0 dk"
        if (totalSeconds < 60L) return if (isEnglish) "~${totalSeconds}s" else "~$totalSeconds sn"

        val totalMinutes = totalSeconds / 60L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L

        return if (isEnglish) {
            when {
                hours > 0L && mins > 0L -> "~${hours}h ${mins}m"
                hours > 0L -> "~${hours}h"
                else -> "~${totalMinutes}m"
            }
        } else {
            when {
                hours > 0L && mins > 0L -> "~$hours sa $mins dk"
                hours > 0L -> "~$hours sa"
                else -> "~$totalMinutes dk"
            }
        }
    }

    fun formatWidgetSavedTime(
        blockedSessions: Long,
        secondsPerSession: Long = DEFAULT_SECONDS_PER_SESSION,
        isEnglish: Boolean = false,
    ): String {
        val formatted = formatSavedTime(blockedSessions, secondsPerSession, isEnglish)
        return if (isEnglish) "$formatted saved" else "$formatted kurtarıldı"
    }

    /**
     * Ekran süresi (UsageStats) için kesin süre biçimlendiricisi (`~` öneki olmadan).
     * Örn: 0 dk, < 1 dk, 42 dk, 1 sa, 3 sa 24 dk (EN: 0m, < 1m, 42m, 1h, 3h 24m).
     */
    fun formatUsageDuration(
        durationMs: Long,
        isEnglish: Boolean = false,
    ): String {
        if (durationMs <= 0L) return if (isEnglish) "0m" else "0 dk"
        val totalSeconds = durationMs / 1000L
        if (totalSeconds < 60L) return if (isEnglish) "< 1m" else "< 1 dk"

        val totalMinutes = totalSeconds / 60L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L

        return if (isEnglish) {
            when {
                hours > 0L && mins > 0L -> "${hours}h ${mins}m"
                hours > 0L -> "${hours}h"
                else -> "${totalMinutes}m"
            }
        } else {
            when {
                hours > 0L && mins > 0L -> "$hours sa $mins dk"
                hours > 0L -> "$hours sa"
                else -> "$totalMinutes dk"
            }
        }
    }

    /**
     * Düne göre ekran süresi değişimi rozeti (örn. "↓ 18 dk", "↑ 24 dk", "=").
     */
    fun formatUsageDelta(
        deltaMs: Long,
        isEnglish: Boolean = false,
    ): String {
        val absMs = kotlin.math.abs(deltaMs)
        if (absMs < 60_000L) return if (isEnglish) "Same" else "Aynı"
        val arrow = if (deltaMs < 0L) "↓" else "↑"
        val body = formatUsageDuration(absMs, isEnglish)
        return "$arrow $body"
    }

    /**
     * 7 günlük grafik ortalama çizgisi için kısa kompakt süre (örn. "2s 45d" / "2h 45m").
     */
    fun formatCompactDuration(
        durationMs: Long,
        isEnglish: Boolean = false,
    ): String {
        if (durationMs <= 0L) return if (isEnglish) "0m" else "0d"
        if (durationMs < 60_000L) return if (isEnglish) "<1m" else "<1d"
        val totalMinutes = durationMs / 60_000L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (isEnglish) {
            when {
                hours > 0L && mins > 0L -> "${hours}h ${mins}m"
                hours > 0L -> "${hours}h"
                else -> "${totalMinutes}m"
            }
        } else {
            when {
                hours > 0L && mins > 0L -> "${hours}s ${mins}d"
                hours > 0L -> "${hours}s"
                else -> "${totalMinutes}d"
            }
        }
    }
}
