package com.noscroll.app.service.detector

import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.FakeUiNode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokDetectorTest {

    private val detector = TikTokDetector()
    private val rules = RuleEngine.DEFAULT_TIKTOK_RULES

    @Test
    fun tiktokFeedViewPager_isDetected() {
        val root = FakeUiNode(
            packageName = "com.zhiliaoapp.musically",
            children = listOf(
                FakeUiNode(
                    viewId = "com.zhiliaoapp.musically:id/feed_view_pager",
                ),
            ),
        )
        val result = detector.analyzeRoots(listOf(root), 1080, 2400, rules)
        assertTrue(result.isTikTokFeedDetected)
    }

    @Test
    fun tiktokSettingsPage_isNotDetected() {
        val root = FakeUiNode(
            packageName = "com.zhiliaoapp.musically",
            children = listOf(
                FakeUiNode(
                    viewId = "com.zhiliaoapp.musically:id/settings_list",
                    text = "Ayarlar ve Gizlilik",
                ),
            ),
        )
        val result = detector.analyzeRoots(listOf(root), 1080, 2400, rules)
        assertFalse(result.isTikTokFeedDetected)
    }
}
