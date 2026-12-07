package com.noscroll.app.data.usage

import java.util.Calendar
import java.util.TimeZone

/**
 * Android UsageEvents akışından yüksek doğruluklu, yerel gece yarısına hizalanmış
 * günlük ve 7 günlük ekran süresi hesaplayan saf Kotlin motoru.
 *
 * Çözülen gerçek Android / OEM sorunları:
 * 1. Yerel gece yarısı: queryUsageStats()'ın UTC/OEM kaymaları yerine yerel 00:00 sınırları.
 * 2. Çoklu Activity geçişi: Aynı uygulama içinde Activity B resumed -> Activity A paused
 *    sırasında oturum erken kapanmaz ve açılış sayısı şişmez.
 * 3. Eksik PAUSED koruması: Farklı paket (ana ekran başlatıcısı dahil) ön plana geldiğinde
 *    açık kalan önceki paket oturumu anında kapatılır.
 * 4. Ekran kilidi koruması: SCREEN_NON_INTERACTIVE / KEYGUARD_SHOWN / DEVICE_SHUTDOWN
 *    olaylarında tüm açık oturumlar kapatılır (gece boyu sahte süre birikmez).
 * 5. Gece yarısı bölme: 23:50 -> 00:15 oturumu Dün (10 dk) ve Bugün (15 dk) olarak bölünür.
 */
object UsageSessionAggregator {

    /** Gece yarısı öncesi başlayan oturumları yakalamak için geriye dönük sorgu tamponu (6 saat). */
    const val LOOKBACK_MS = 6L * 60L * 60L * 1000L

    /** 1 saniyeden kısa anlık gürültü geçişlerini listeden temizler. */
    const val MIN_APP_DURATION_MS = 1_000L

    /** Sistem saati sıçraması veya kayıp olaylara karşı tek oturum güvenlik tavanı (12 saat). */
    const val MAX_SINGLE_SESSION_MS = 12L * 60L * 60L * 1000L

    /** Aynı uygulamaya 2 sn içinde geri dönen geçici sistem penceresi açılış sayacını şişirmez. */
    const val SAME_APP_LAUNCH_COOLDOWN_MS = 2_000L

    private data class ComponentKey(val packageName: String, val className: String)
    private data class TimeInterval(val startMs: Long, val endMs: Long)
    private data class PackageInterval(val packageName: String, val startMs: Long, val endMs: Long)

    /**
     * [nowMs] dahil son [dayCount] (varsayılan 7) yerel takvim günü için DST-güvenli
     * [DayWindow] listesi oluşturur. İlk eleman en eski gün, son eleman bugündür.
     */
    fun buildLastDayWindows(
        nowMs: Long,
        dayCount: Int = 7,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<DayWindow> {
        require(dayCount >= 1) { "dayCount must be >= 1" }
        val windows = ArrayList<DayWindow>(dayCount)

        for (offset in (dayCount - 1) downTo 0) {
            val dayStartCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = dayStartCal.timeInMillis
            val endMs = if (offset == 0) {
                nowMs.coerceAtLeast(startMs)
            } else {
                val nextDayCal = (dayStartCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                nextDayCal.timeInMillis
            }
            val dayKey = dayStartCal.get(Calendar.YEAR) * 10_000 +
                (dayStartCal.get(Calendar.MONTH) + 1) * 100 +
                dayStartCal.get(Calendar.DAY_OF_MONTH)

            windows.add(
                DayWindow(
                    dayKey = dayKey,
                    startMs = startMs,
                    endMs = endMs,
                    dayOfWeek = dayStartCal.get(Calendar.DAY_OF_WEEK),
                    dayOfMonth = dayStartCal.get(Calendar.DAY_OF_MONTH),
                    monthIndex = dayStartCal.get(Calendar.MONTH),
                ),
            )
        }
        return windows
    }

    /**
     * Kronolojik [events] akışını işleyip her [DayWindow] için uygulama bazlı süre ve açılış
     * özetlerini çıkarır.
     *
     * Önemli: [events] içindeki hariç tutulan paketler (ör. ana ekran başlatıcısı) yine de
     * durum makinesinden geçirilir ki önceki uygulamanın oturumunu zamanında kapatsın;
     * yalnızca sonuç çıktısı [includedPackages] ile filtrelenir.
     */
    fun aggregate(
        events: List<RawUsageEvent>,
        dayWindows: List<DayWindow>,
        includedPackages: Set<String>,
        nowMs: Long,
    ): WeeklyUsageReport {
        if (dayWindows.isEmpty()) {
            return WeeklyUsageReport(days = emptyList(), generatedAtMs = nowMs)
        }

        val sortedEvents = events.sortedBy { it.timestampMs }
        val activeComponents = LinkedHashMap<ComponentKey, Long>()
        val rawIntervals = ArrayList<PackageInterval>()
        val launchTimestamps = HashMap<String, MutableList<Long>>()

        var lastForegroundPackage: String? = null
        var lastCloseMs = Long.MIN_VALUE

        fun closeComponent(key: ComponentKey, endMs: Long) {
            val startMs = activeComponents.remove(key) ?: return
            if (endMs > startMs) {
                val boundedEnd = minOf(endMs, startMs + MAX_SINGLE_SESSION_MS)
                rawIntervals.add(PackageInterval(key.packageName, startMs, boundedEnd))
            }
        }

        fun closeOtherPackages(exceptPackage: String, endMs: Long) {
            val staleKeys = activeComponents.keys.filter { it.packageName != exceptPackage }
            for (key in staleKeys) {
                closeComponent(key, endMs)
            }
        }

        fun closeAll(endMs: Long) {
            val allKeys = activeComponents.keys.toList()
            for (key in allKeys) {
                closeComponent(key, endMs)
            }
            lastForegroundPackage = null
            lastCloseMs = endMs
        }

        for (event in sortedEvents) {
            if (event.timestampMs > nowMs) continue

            when (event.type) {
                RawUsageEventType.ACTIVITY_RESUMED -> {
                    val pkg = event.packageName
                    if (pkg.isEmpty()) continue

                    closeOtherPackages(exceptPackage = pkg, endMs = event.timestampMs)

                    val pkgAlreadyActive = activeComponents.keys.any { it.packageName == pkg }
                    val isNewLaunch = !pkgAlreadyActive && (
                        lastForegroundPackage != pkg ||
                            (event.timestampMs - lastCloseMs) >= SAME_APP_LAUNCH_COOLDOWN_MS
                        )
                    if (isNewLaunch && pkg in includedPackages) {
                        launchTimestamps.getOrPut(pkg) { ArrayList() }.add(event.timestampMs)
                    }

                    lastForegroundPackage = pkg
                    val key = ComponentKey(pkg, event.className.orEmpty())
                    if (!activeComponents.containsKey(key)) {
                        activeComponents[key] = event.timestampMs
                    }
                }

                RawUsageEventType.ACTIVITY_PAUSED,
                RawUsageEventType.ACTIVITY_STOPPED,
                -> {
                    val pkg = event.packageName
                    if (pkg.isEmpty()) continue

                    val cls = event.className.orEmpty()
                    val exactKey = ComponentKey(pkg, cls)
                    if (activeComponents.containsKey(exactKey)) {
                        closeComponent(exactKey, event.timestampMs)
                    } else if (cls.isEmpty()) {
                        val pkgKeys = activeComponents.keys.filter { it.packageName == pkg }
                        for (k in pkgKeys) {
                            closeComponent(k, event.timestampMs)
                        }
                    } else if (event.type == RawUsageEventType.ACTIVITY_PAUSED) {
                        // Bazı OEM'lerde PAUSED farklı veya null className ile gelebilir:
                        // yalnızca bu pakete ait tek açık bileşen varsa kapat.
                        val pkgKeys = activeComponents.keys.filter { it.packageName == pkg }
                        if (pkgKeys.size == 1 && pkgKeys[0].className.isEmpty()) {
                            closeComponent(pkgKeys[0], event.timestampMs)
                        }
                    }

                    if (activeComponents.keys.none { it.packageName == pkg }) {
                        lastCloseMs = event.timestampMs
                    }
                }

                RawUsageEventType.SCREEN_OFF -> {
                    closeAll(event.timestampMs)
                }

                RawUsageEventType.SCREEN_ON -> {
                    // Ekran açıldı; bir Activity RESUMED olana kadar süre başlamaz.
                }
            }
        }

        // Rapor anında hala ön planda olan aktif bileşeni nowMs anında kapat
        closeAll(nowMs)

        // Her gün penceresi için kırpma, çakışma birleştirme ve sıralama
        val daySummaries = dayWindows.map { window ->
            val perPackageIntervals = HashMap<String, MutableList<TimeInterval>>()

            for (interval in rawIntervals) {
                if (interval.packageName !in includedPackages) continue
                if (interval.endMs <= window.startMs || interval.startMs >= window.endMs) continue
                val clippedStart = maxOf(interval.startMs, window.startMs)
                val clippedEnd = minOf(interval.endMs, window.endMs)
                if (clippedEnd > clippedStart) {
                    perPackageIntervals
                        .getOrPut(interval.packageName) { ArrayList() }
                        .add(TimeInterval(clippedStart, clippedEnd))
                }
            }

            val dayApps = ArrayList<AppDayUsage>()
            val survivingIntervals = ArrayList<TimeInterval>()

            for ((pkg, intervals) in perPackageIntervals) {
                val merged = mergeIntervals(intervals)
                val durationMs = merged.sumOf { it.endMs - it.startMs }
                if (durationMs >= MIN_APP_DURATION_MS) {
                    val launchesInDay = launchTimestamps[pkg]?.count { ts ->
                        ts >= window.startMs && ts < window.endMs
                    } ?: 0
                    // Gece yarısından devreden oturumda gün içinde yeni açılış olmasa bile en az 0 gösterilir
                    dayApps.add(
                        AppDayUsage(
                            packageName = pkg,
                            durationMs = durationMs,
                            launchCount = launchesInDay,
                        ),
                    )
                    survivingIntervals.addAll(merged)
                }
            }

            dayApps.sortWith(compareByDescending<AppDayUsage> { it.durationMs }.thenBy { it.packageName })

            val mergedDayTotal = mergeIntervals(survivingIntervals)
            val totalDurationMs = mergedDayTotal.sumOf { it.endMs - it.startMs }
            val totalLaunches = dayApps.sumOf { it.launchCount }

            DayUsageSummary(
                window = window,
                totalDurationMs = totalDurationMs,
                totalLaunches = totalLaunches,
                apps = dayApps,
            )
        }

        return WeeklyUsageReport(
            days = daySummaries,
            generatedAtMs = nowMs,
        )
    }

    private fun mergeIntervals(intervals: List<TimeInterval>): List<TimeInterval> {
        if (intervals.size <= 1) return intervals
        val sorted = intervals.sortedBy { it.startMs }
        val result = ArrayList<TimeInterval>(sorted.size)
        var currentStart = sorted[0].startMs
        var currentEnd = sorted[0].endMs

        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.startMs <= currentEnd) {
                if (next.endMs > currentEnd) {
                    currentEnd = next.endMs
                }
            } else {
                result.add(TimeInterval(currentStart, currentEnd))
                currentStart = next.startMs
                currentEnd = next.endMs
            }
        }
        result.add(TimeInterval(currentStart, currentEnd))
        return result
    }
}
