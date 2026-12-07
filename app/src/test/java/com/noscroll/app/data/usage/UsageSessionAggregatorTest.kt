package com.noscroll.app.data.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * UsageSessionAggregator için kapsamlı saf JVM birim testleri.
 * Gerçek Android / OEM uç durumlarını (gece yarısı geçişi, çoklu Activity geçişi,
 * eksik PAUSED, ana ekran başlatıcısı, ekran kilidi ve 7 günlük özet) doğrular.
 */
class UsageSessionAggregatorTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val minMs = 60_000L
    private val hourMs = 60L * minMs

    private fun utcTime(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int = 0, second: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun buildLastDayWindows_alignsExactLocalMidnightsAndNow() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 15, 30)
        val windows = UsageSessionAggregator.buildLastDayWindows(nowMs = now, dayCount = 7, timeZone = utc)

        assertEquals(7, windows.size)
        assertEquals(20261201, windows.first().dayKey)
        assertEquals(20261207, windows.last().dayKey)
        assertEquals(utcTime(2026, Calendar.DECEMBER, 1, 0, 0), windows.first().startMs)
        assertEquals(utcTime(2026, Calendar.DECEMBER, 2, 0, 0), windows.first().endMs)
        assertEquals(utcTime(2026, Calendar.DECEMBER, 7, 0, 0), windows.last().startMs)
        assertEquals(now, windows.last().endMs)
    }

    @Test
    fun singleAppSession_countsExactDurationAndSingleLaunch() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 12, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val events = listOf(
            RawUsageEvent("com.google.android.youtube", "MainActivity", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 7, 10, 0)),
            RawUsageEvent("com.google.android.youtube", "MainActivity", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 7, 10, 25)),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.google.android.youtube"),
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(25 * minMs, today.totalDurationMs)
        assertEquals(1, today.totalLaunches)
        assertEquals(1, today.apps.size)
        assertEquals("com.google.android.youtube", today.apps[0].packageName)
        assertEquals(25 * minMs, today.apps[0].durationMs)
        assertEquals(1, today.apps[0].launchCount)
    }

    @Test
    fun intraAppMultiActivityOverlap_keepsContinuousDurationAndSingleLaunch() {
        // Android'de aynı uygulama içinde Activity B, Activity A pause olmadan önce resume olur.
        val now = utcTime(2026, Calendar.DECEMBER, 7, 12, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val t0 = utcTime(2026, Calendar.DECEMBER, 7, 9, 0)
        val events = listOf(
            RawUsageEvent("com.instagram.android", "FeedActivity", RawUsageEventType.ACTIVITY_RESUMED, t0),
            RawUsageEvent("com.instagram.android", "PostActivity", RawUsageEventType.ACTIVITY_RESUMED, t0 + 5 * minMs),
            RawUsageEvent("com.instagram.android", "FeedActivity", RawUsageEventType.ACTIVITY_PAUSED, t0 + 5 * minMs + 200L),
            RawUsageEvent("com.instagram.android", "PostActivity", RawUsageEventType.ACTIVITY_PAUSED, t0 + 20 * minMs),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.instagram.android"),
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(20 * minMs, today.totalDurationMs)
        assertEquals(1, today.apps[0].launchCount)
    }

    @Test
    fun missingPausedOnAppSwitch_closesPreviousPackageAtSwitchTime() {
        // MIUI/Samsung'da önceki uygulamanın PAUSED olayı düşse bile sonraki uygulama RESUMED olunca kapanmalıdır.
        val now = utcTime(2026, Calendar.DECEMBER, 7, 12, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val t0 = utcTime(2026, Calendar.DECEMBER, 7, 10, 0)
        val events = listOf(
            RawUsageEvent("com.google.android.youtube", "Main", RawUsageEventType.ACTIVITY_RESUMED, t0),
            // YouTube için PAUSED hiç gelmedi; 15 dk sonra Chrome açıldı:
            RawUsageEvent("com.android.chrome", "Main", RawUsageEventType.ACTIVITY_RESUMED, t0 + 15 * minMs),
            RawUsageEvent("com.android.chrome", "Main", RawUsageEventType.ACTIVITY_PAUSED, t0 + 25 * minMs),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.google.android.youtube", "com.android.chrome"),
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(25 * minMs, today.totalDurationMs)
        assertEquals(15 * minMs, today.apps.first { it.packageName == "com.google.android.youtube" }.durationMs)
        assertEquals(10 * minMs, today.apps.first { it.packageName == "com.android.chrome" }.durationMs)
    }

    @Test
    fun excludedHomeLauncherResume_stillClosesPreviousAppWithoutAppearingInResults() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 12, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val t0 = utcTime(2026, Calendar.DECEMBER, 7, 10, 0)
        val events = listOf(
            RawUsageEvent("com.whatsapp", "Home", RawUsageEventType.ACTIVITY_RESUMED, t0),
            // WhatsApp PAUSED vermeden kullanıcı Ana Ekran'a döndü:
            RawUsageEvent("com.miui.home", "Launcher", RawUsageEventType.ACTIVITY_RESUMED, t0 + 12 * minMs),
            RawUsageEvent("com.miui.home", "Launcher", RawUsageEventType.ACTIVITY_PAUSED, t0 + 40 * minMs),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.whatsapp"), // Launcher hariç
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(12 * minMs, today.totalDurationMs)
        assertEquals(1, today.apps.size)
        assertEquals("com.whatsapp", today.apps[0].packageName)
    }

    @Test
    fun screenOffAndKeyguard_closeOpenSessionsPreventingOvernightInflation() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 9, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val events = listOf(
            RawUsageEvent("com.instagram.android", "Main", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 7, 1, 0)),
            // Ekran 8 dk sonra kapandı; PAUSED gelmedi:
            RawUsageEvent("android", null, RawUsageEventType.SCREEN_OFF, utcTime(2026, Calendar.DECEMBER, 7, 1, 8)),
            RawUsageEvent("android", null, RawUsageEventType.SCREEN_ON, utcTime(2026, Calendar.DECEMBER, 7, 8, 30)),
            RawUsageEvent("com.instagram.android", "Main", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 7, 8, 31)),
            RawUsageEvent("com.instagram.android", "Main", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 7, 8, 36)),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.instagram.android"),
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(13 * minMs, today.totalDurationMs)
        assertEquals(2, today.apps[0].launchCount)
    }

    @Test
    fun crossMidnightSession_splitsAccuratelyBetweenYesterdayAndToday() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 10, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val events = listOf(
            RawUsageEvent("com.google.android.youtube", "Watch", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 6, 23, 50)),
            RawUsageEvent("com.google.android.youtube", "Watch", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 7, 0, 15)),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.google.android.youtube"),
            nowMs = now,
        )

        assertEquals(10 * minMs, report.yesterday!!.totalDurationMs)
        assertEquals(15 * minMs, report.today!!.totalDurationMs)
        assertEquals(5 * minMs, report.deltaVsYesterdayMs)
        assertEquals(25 * minMs, report.weekTotalMs)
        // 2 aktif gün -> ortalama 12.5 dk
        assertEquals((25 * minMs) / 2L, report.dailyAverageMs)
    }

    @Test
    fun stillForegroundAtNow_closesCleanlyAtNowMs() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 11, 10)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val events = listOf(
            RawUsageEvent("com.noscroll.app", "MainActivity", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 7, 11, 5)),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.noscroll.app"),
            nowMs = now,
        )

        assertEquals(5 * minMs, report.today!!.totalDurationMs)
    }

    @Test
    fun subSecondNoiseIsFilteredOutAndEmptyYesterdayYieldsNullDelta() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 11, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val t0 = utcTime(2026, Calendar.DECEMBER, 7, 10, 0)
        val events = listOf(
            RawUsageEvent("com.noise.app", "A", RawUsageEventType.ACTIVITY_RESUMED, t0),
            RawUsageEvent("com.noise.app", "A", RawUsageEventType.ACTIVITY_PAUSED, t0 + 450L),
            RawUsageEvent("com.real.app", "B", RawUsageEventType.ACTIVITY_RESUMED, t0 + 10_000L),
            RawUsageEvent("com.real.app", "B", RawUsageEventType.ACTIVITY_PAUSED, t0 + 70_000L),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.noise.app", "com.real.app"),
            nowMs = now,
        )

        val today = report.today!!
        assertEquals(1, today.apps.size)
        assertEquals("com.real.app", today.apps[0].packageName)
        assertEquals(60_000L, today.totalDurationMs)
        assertNull(report.deltaVsYesterdayMs)
    }

    @Test
    fun weeklyReport_computesAggregatedRankingAndPerAppSevenDaySeries() {
        val now = utcTime(2026, Calendar.DECEMBER, 7, 18, 0)
        val windows = UsageSessionAggregator.buildLastDayWindows(now, 7, utc)
        val events = listOf(
            // 3 gün önce: YouTube 1 sa
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 4, 14, 0)),
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 4, 15, 0)),
            // Dün: Instagram 2 sa, YouTube 30 dk
            RawUsageEvent("com.instagram.android", "M", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 6, 10, 0)),
            RawUsageEvent("com.instagram.android", "M", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 6, 12, 0)),
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 6, 13, 0)),
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 6, 13, 30)),
            // Bugün: YouTube 45 dk
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_RESUMED, utcTime(2026, Calendar.DECEMBER, 7, 9, 0)),
            RawUsageEvent("com.google.android.youtube", "M", RawUsageEventType.ACTIVITY_PAUSED, utcTime(2026, Calendar.DECEMBER, 7, 9, 45)),
        )

        val report = UsageSessionAggregator.aggregate(
            events = events,
            dayWindows = windows,
            includedPackages = setOf("com.google.android.youtube", "com.instagram.android"),
            nowMs = now,
        )

        val ranked = report.aggregatedAppsForWeek()
        assertEquals(2, ranked.size)
        // Instagram 120 dk > YouTube 135 dk -> YouTube birinci sırada olmalı!
        assertEquals("com.google.android.youtube", ranked[0].packageName)
        assertEquals(135 * minMs, ranked[0].durationMs)
        assertEquals(3, ranked[0].launchCount)
        assertEquals("com.instagram.android", ranked[1].packageName)
        assertEquals(2 * hourMs, ranked[1].durationMs)

        val ytSeries = report.appSevenDayDurations("com.google.android.youtube")
        assertEquals(7, ytSeries.size)
        assertEquals(hourMs, ytSeries[3])        // 4 Aralık
        assertEquals(30 * minMs, ytSeries[5])    // 6 Aralık (Dün)
        assertEquals(45 * minMs, ytSeries[6])    // 7 Aralık (Bugün)
        assertEquals(45 * minMs, report.appTodayDuration("com.google.android.youtube"))
        assertEquals(3, report.appSevenDayLaunches("com.google.android.youtube"))
        assertTrue(report.deltaVsYesterdayMs!! < 0L)
    }
}
