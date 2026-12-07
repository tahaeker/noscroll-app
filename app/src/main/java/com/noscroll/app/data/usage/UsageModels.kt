package com.noscroll.app.data.usage

/**
 * Ekran süresi sekmesinde seçilebilen zaman pencereleri.
 */
enum class UsagePeriod {
    TODAY,
    YESTERDAY,
    SEVEN_DAYS,
}

/**
 * Android UsageEvents.Event tiplerinin platformdan bağımsız, saf JVM test edilebilir karşılığı.
 */
enum class RawUsageEventType {
    ACTIVITY_RESUMED,
    ACTIVITY_PAUSED,
    ACTIVITY_STOPPED,
    SCREEN_ON,
    SCREEN_OFF,
}

data class RawUsageEvent(
    val packageName: String,
    val className: String?,
    val type: RawUsageEventType,
    val timestampMs: Long,
)

/**
 * Yerel gece yarısına hizalanmış tek bir takvim günü penceresi.
 * [dayOfWeek] Calendar.SUNDAY(1)..Calendar.SATURDAY(7), [monthIndex] 0..11 (Calendar.JANUARY..DECEMBER).
 */
data class DayWindow(
    val dayKey: Int,
    val startMs: Long,
    val endMs: Long,
    val dayOfWeek: Int,
    val dayOfMonth: Int,
    val monthIndex: Int,
)

data class AppDayUsage(
    val packageName: String,
    val durationMs: Long,
    val launchCount: Int,
)

data class DayUsageSummary(
    val window: DayWindow,
    val totalDurationMs: Long,
    val totalLaunches: Int,
    val apps: List<AppDayUsage>,
)

/**
 * Son 7 takvim gününün yerel gece yarısı dilimlerine ayrılmış ekran süresi raporu.
 * [days] kronolojik sıradadır: ilk eleman 6 gün önce, son eleman bugün.
 */
data class WeeklyUsageReport(
    val days: List<DayUsageSummary>,
    val generatedAtMs: Long,
) {
    val today: DayUsageSummary?
        get() = days.lastOrNull()

    val yesterday: DayUsageSummary?
        get() = if (days.size >= 2) days[days.size - 2] else null

    val weekTotalMs: Long
        get() = days.sumOf { it.totalDurationMs }

    val weekTotalLaunches: Int
        get() = days.sumOf { it.totalLaunches }

    /**
     * Veri bulunan (0 ms üstü) günler üzerinden günlük ortalama.
     * OEM'in 5 günden eski UsageEvents kayıtlarını temizlediği cihazlarda ortalamayı yapay olarak düşürmez.
     */
    val dailyAverageMs: Long
        get() {
            if (weekTotalMs <= 0L) return 0L
            val activeDays = days.count { it.totalDurationMs > 0L }.coerceAtLeast(1)
            return weekTotalMs / activeDays
        }

    /** Bugün ile dün arasındaki süre farkı (dün veri yoksa null). */
    val deltaVsYesterdayMs: Long?
        get() {
            val todayTotal = today?.totalDurationMs ?: return null
            val yesterdayTotal = yesterday?.totalDurationMs ?: return null
            if (yesterdayTotal <= 0L) return null
            return todayTotal - yesterdayTotal
        }

    fun aggregatedAppsForWeek(): List<AppDayUsage> {
        val durations = HashMap<String, Long>()
        val launches = HashMap<String, Int>()
        for (day in days) {
            for (app in day.apps) {
                durations[app.packageName] = (durations[app.packageName] ?: 0L) + app.durationMs
                launches[app.packageName] = (launches[app.packageName] ?: 0) + app.launchCount
            }
        }
        return durations.entries
            .map { (pkg, dur) ->
                AppDayUsage(
                    packageName = pkg,
                    durationMs = dur,
                    launchCount = launches[pkg] ?: 0,
                )
            }
            .sortedWith(compareByDescending<AppDayUsage> { it.durationMs }.thenBy { it.packageName })
    }

    fun appSevenDayDurations(packageName: String): List<Long> =
        days.map { day -> day.apps.firstOrNull { it.packageName == packageName }?.durationMs ?: 0L }

    fun appTodayDuration(packageName: String): Long =
        today?.apps?.firstOrNull { it.packageName == packageName }?.durationMs ?: 0L

    fun appSevenDayAverage(packageName: String): Long {
        val series = appSevenDayDurations(packageName)
        val total = series.sum()
        if (total <= 0L) return 0L
        val activeDays = days.count { it.totalDurationMs > 0L }.coerceAtLeast(1)
        return total / activeDays
    }

    fun appSevenDayLaunches(packageName: String): Int =
        days.sumOf { day -> day.apps.firstOrNull { it.packageName == packageName }?.launchCount ?: 0 }
}

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val durationMs: Long,
    val shareFraction: Float,
    val sharePercent: Int,
    val launchCount: Int,
    val protectedPlatformId: String? = null,
    val protectedBlockedCount: Long = 0L,
)

data class ScreenTimeUiState(
    val hasUsagePermission: Boolean = false,
    val isLoading: Boolean = false,
    val selectedPeriod: UsagePeriod = UsagePeriod.TODAY,
    val selectedDayIndexInWeek: Int? = null,
    val report: WeeklyUsageReport? = null,
    val displayApps: List<AppUsageItem> = emptyList(),
    val heroDurationMs: Long = 0L,
    val totalLaunches: Int = 0,
    val deltaVsYesterdayMs: Long? = null,
    val dailyAverageMs: Long = 0L,
    val weekTotalMs: Long = 0L,
)
