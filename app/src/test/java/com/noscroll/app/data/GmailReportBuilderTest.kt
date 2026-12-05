package com.noscroll.app.data

import com.noscroll.app.ui.DeviceOemHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GmailReportBuilderTest {

    private val sampleMetrics = AppSettings.MetricsSnapshot(
        totalBlockedSessions = 100,
        todayBlockedSessions = 8,
        youtubeBlocked = 45,
        instagramBlocked = 35,
        browserBlocked = 12,
        tiktokBlocked = 8,
    )

    private val sampleConfig = AppSettings.ConfigSnapshot(
        youtubeEnabled = true,
        instagramEnabled = true,
        browserEnabled = true,
        tiktokEnabled = false,
        pausedUntilTimestamp = 0L,
    )

    @Test
    fun buildStatsReport_containsStructuredSubjectSummaryAndJsonBlock() {
        val draft = GmailReportBuilder.buildStatsReport(
            metrics = sampleMetrics,
            config = sampleConfig,
            oemFamily = DeviceOemHelper.OemFamily.XIAOMI,
            sdkInt = 36,
            appVersion = "2.0.0",
            dateIso = "2026-12-05",
            recipient = "test@example.com",
        )

        assertEquals("test@example.com", draft.recipient)
        assertEquals("[NoScroll İstatistik] v2.0.0 | XIAOMI | API 36 | 2026-12-05", draft.subject)
        assertTrue(draft.body.contains("Toplam Engellenen Oturum: 100"))
        assertTrue(draft.body.contains("Tahmini Kurtarılan Süre: ~50 dk (3000 sn)"))
        assertTrue(draft.body.contains(GmailReportBuilder.STATS_BLOCK_START))
        assertTrue(draft.body.contains("\"total\":100"))
        assertTrue(draft.body.contains("\"yt\":45"))
        assertTrue(draft.body.contains("\"ig\":35"))
        assertTrue(draft.body.contains("\"oem\":\"XIAOMI\""))
        assertTrue(draft.body.contains(GmailReportBuilder.STATS_BLOCK_END))
    }

    @Test
    fun buildFeedbackReport_formatsCategoryTitleDescriptionAndOptionalStats() {
        val withStats = GmailReportBuilder.buildFeedbackReport(
            category = FeedbackCategory.FEATURE_REQUEST,
            title = "Zamanlayıcı modu",
            description = "Gece 23:00 sonrası sıkı mod harika olur.",
            includeStats = true,
            metrics = sampleMetrics,
            config = sampleConfig,
            oemFamily = DeviceOemHelper.OemFamily.SAMSUNG,
            sdkInt = 35,
            appVersion = "2.0.0",
            dateIso = "2026-12-05",
            recipient = "test@example.com",
        )

        assertEquals("[NoScroll Görüş - Özellik İsteği] Zamanlayıcı modu | v2.0.0", withStats.subject)
        assertTrue(withStats.body.contains("Kategori: Özellik İsteği (feature)"))
        assertTrue(withStats.body.contains("Gece 23:00 sonrası sıkı mod harika olur."))
        assertTrue(withStats.body.contains(GmailReportBuilder.STATS_BLOCK_START))

        val withoutStats = GmailReportBuilder.buildFeedbackReport(
            category = FeedbackCategory.BUG_REPORT,
            title = "",
            description = "Örnek hata mesajı",
            includeStats = false,
            metrics = sampleMetrics,
            config = sampleConfig,
            oemFamily = DeviceOemHelper.OemFamily.SAMSUNG,
            sdkInt = 35,
            appVersion = "2.0.0",
            dateIso = "2026-12-05",
        )

        assertEquals("[NoScroll Görüş - Hata Bildirimi] Hata Bildirimi | v2.0.0", withoutStats.subject)
        assertFalse(withoutStats.body.contains(GmailReportBuilder.STATS_BLOCK_START))
    }

    @Test
    fun defaultFeedbackRecipient_matchesConfiguredAddress() {
        assertEquals("noscrollfeedback@gmail.com", FeedbackConfig.RECIPIENT_EMAIL)
        val draft = GmailReportBuilder.buildStatsReport(
            metrics = sampleMetrics,
            config = sampleConfig,
            oemFamily = DeviceOemHelper.OemFamily.GENERIC_ANDROID,
            sdkInt = 35,
            appVersion = "2.0.0",
            dateIso = "2026-12-05",
        )
        assertEquals("noscrollfeedback@gmail.com", draft.recipient)
    }
}
