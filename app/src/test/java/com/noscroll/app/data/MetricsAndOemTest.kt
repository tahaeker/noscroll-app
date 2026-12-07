package com.noscroll.app.data

import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.ui.DeviceOemHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetricsAndOemTest {

    @Test
    fun metricsFormatter_calculatesRealistic30SecPerSession() {
        assertEquals("0 dk", MetricsFormatter.formatSavedTime(0))
        assertEquals("~30 sn", MetricsFormatter.formatSavedTime(1))
        assertEquals("~1 dk", MetricsFormatter.formatSavedTime(2))
        assertEquals("~5 dk", MetricsFormatter.formatSavedTime(10))
        assertEquals("~1 sa", MetricsFormatter.formatSavedTime(120))
        assertEquals("~1 sa 2 dk", MetricsFormatter.formatSavedTime(125))
        assertEquals("~30 sn kurtarıldı", MetricsFormatter.formatWidgetSavedTime(1))
    }

    @Test
    fun metricsFormatter_formatsExactUsageDurationAndDeltaBilingually() {
        assertEquals("0 dk", MetricsFormatter.formatUsageDuration(0L, isEnglish = false))
        assertEquals("0m", MetricsFormatter.formatUsageDuration(0L, isEnglish = true))
        assertEquals("< 1 dk", MetricsFormatter.formatUsageDuration(35_000L, isEnglish = false))
        assertEquals("< 1m", MetricsFormatter.formatUsageDuration(35_000L, isEnglish = true))
        assertEquals("42 dk", MetricsFormatter.formatUsageDuration(42 * 60_000L, isEnglish = false))
        assertEquals("42m", MetricsFormatter.formatUsageDuration(42 * 60_000L, isEnglish = true))
        assertEquals("2 sa", MetricsFormatter.formatUsageDuration(120 * 60_000L, isEnglish = false))
        assertEquals("2h", MetricsFormatter.formatUsageDuration(120 * 60_000L, isEnglish = true))
        assertEquals("3 sa 24 dk", MetricsFormatter.formatUsageDuration(204 * 60_000L, isEnglish = false))
        assertEquals("3h 24m", MetricsFormatter.formatUsageDuration(204 * 60_000L, isEnglish = true))

        assertEquals("↓ 18 dk", MetricsFormatter.formatUsageDelta(-18 * 60_000L, isEnglish = false))
        assertEquals("↑ 24m", MetricsFormatter.formatUsageDelta(24 * 60_000L, isEnglish = true))
        assertEquals("Aynı", MetricsFormatter.formatUsageDelta(20_000L, isEnglish = false))
        assertEquals("Same", MetricsFormatter.formatUsageDelta(-20_000L, isEnglish = true))
        assertEquals("0d", MetricsFormatter.formatCompactDuration(0L, isEnglish = false))
        assertEquals("<1d", MetricsFormatter.formatCompactDuration(35_000L, isEnglish = false))
        assertEquals("<1m", MetricsFormatter.formatCompactDuration(35_000L, isEnglish = true))
        assertEquals("2s 45d", MetricsFormatter.formatCompactDuration(165 * 60_000L, isEnglish = false))
        assertEquals("2h 45m", MetricsFormatter.formatCompactDuration(165 * 60_000L, isEnglish = true))
    }

    @Test
    fun oemHelper_detectsManufacturersAccurately() {
        assertEquals(DeviceOemHelper.OemFamily.SAMSUNG, DeviceOemHelper.detectOemFamily("samsung", "samsung"))
        assertEquals(DeviceOemHelper.OemFamily.XIAOMI, DeviceOemHelper.detectOemFamily("Xiaomi", "POCO"))
        assertEquals(DeviceOemHelper.OemFamily.OPPO_REALME_ONEPLUS, DeviceOemHelper.detectOemFamily("OnePlus", "OnePlus"))
        assertEquals(DeviceOemHelper.OemFamily.HUAWEI_HONOR, DeviceOemHelper.detectOemFamily("HUAWEI", "HONOR"))
        assertEquals(DeviceOemHelper.OemFamily.GENERIC_ANDROID, DeviceOemHelper.detectOemFamily("Google", "google"))

        val samsungProfile = DeviceOemHelper.getProfile("samsung", "samsung")
        assertTrue(samsungProfile.cardTitle.contains("Samsung"))
    }

    @Test
    fun ruleEngine_fallsBackSafelyWhenFieldsEmpty() {
        RuleEngine.resetToDefaults()
        RuleEngine.parseFromJson("""{"instagram":{"story_text_veto_identifiers":[]}}""")
        assertTrue(RuleEngine.getInstagramRules().storyTextVetoIdentifiers.isNotEmpty())
        assertTrue(RuleEngine.getYouTubeRules().reelContainerPatterns.isNotEmpty())
        RuleEngine.resetToDefaults()
    }
}
