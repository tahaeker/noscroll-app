package com.noscroll.app.service.detector

import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.FakeUiNode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserDetectorTest {

    private val detector = BrowserDetector()
    private val rules = RuleEngine.DEFAULT_BROWSER_RULES

    @Test
    fun chromeYouTubeShortsUrl_isDetected() {
        val root = FakeUiNode(
            packageName = "com.android.chrome",
            children = listOf(
                FakeUiNode(
                    viewId = "com.android.chrome:id/url_bar",
                    text = "https://m.youtube.com/shorts/abc123XYZ",
                ),
            ),
        )
        assertTrue(detector.analyzeRoots(listOf(root), rules))
    }

    @Test
    fun samsungBrowserInstagramReelsUrl_isDetected() {
        val root = FakeUiNode(
            packageName = "com.sec.android.app.sbrowser",
            children = listOf(
                FakeUiNode(
                    viewId = "com.sec.android.app.sbrowser:id/location_bar_edit_text",
                    text = "instagram.com/reels/C8x9Abc/",
                ),
            ),
        )
        assertTrue(detector.analyzeRoots(listOf(root), rules))
    }

    @Test
    fun normalYouTubeWatchPage_withShortsInTitle_isNotBlocked() {
        val root = FakeUiNode(
            packageName = "com.android.chrome",
            children = listOf(
                FakeUiNode(
                    viewId = "com.android.chrome:id/url_bar",
                    text = "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
                ),
                FakeUiNode(
                    text = "YouTube Shorts Stratejisi - 30 Dakikalık Eğitim",
                ),
            ),
        )
        assertFalse(detector.analyzeRoots(listOf(root), rules))
    }

    @Test
    fun edgeAndVivaldiPackages_areSupported() {
        assertTrue(detector.canHandle("com.microsoft.emmx"))
        assertTrue(detector.canHandle("com.vivaldi.browser"))
    }

    // --- Tekil reel gönderisi (/reel/{id}) vs. Reels akışı (/reels) ayrımı ---
    // Kullanıcı kararı: bilerek açılan TEK bir reel gönderisi sonsuz akış değildir, izin verilir;
    // yalnızca çoğul "/reels" (Reels sekmesi / sonsuz akış) engellenir.

    @Test
    fun instagramSingleReelPost_isNotBlocked() {
        val root = FakeUiNode(
            packageName = "com.android.chrome",
            children = listOf(
                FakeUiNode(
                    viewId = "com.android.chrome:id/url_bar",
                    text = "https://www.instagram.com/reel/C8x9AbcDEf/",
                ),
            ),
        )
        assertFalse(detector.analyzeRoots(listOf(root), rules))
    }

    @Test
    fun singleReelPermalink_isNotReelsFeed() {
        assertFalse(detector.isWebInstagramReelsUrl("https://www.instagram.com/reel/C8x9AbcDEf/"))
        assertFalse(detector.isWebInstagramReelsUrl("instagram.com/reel/C8x9AbcDEf/?igsh=xyz"))
    }

    @Test
    fun reelsFeedPaths_areReelsFeed() {
        assertTrue(detector.isWebInstagramReelsUrl("https://www.instagram.com/reels/"))
        assertTrue(detector.isWebInstagramReelsUrl("https://www.instagram.com/reels/C8x9AbcDEf/"))
    }
}
