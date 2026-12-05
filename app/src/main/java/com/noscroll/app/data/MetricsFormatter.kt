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
}
