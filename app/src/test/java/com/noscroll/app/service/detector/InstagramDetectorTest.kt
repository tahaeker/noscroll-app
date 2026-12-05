package com.noscroll.app.service.detector

import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.FakeUiNode
import com.noscroll.app.service.core.tree.UiBounds
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramDetectorTest {

    private val detector = InstagramDetector()
    private val rules = RuleEngine.DEFAULT_INSTAGRAM_RULES
    private val screenW = 1080
    private val screenH = 2400

    @Test
    fun reelsTabSelected_isDetected() {
        val root = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.instagram.android:id/reels_tab",
                    contentDescription = "Reels",
                    isSelected = true,
                    bounds = UiBounds(400, 2200, 600, 2380),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("Seçili Reels sekmesi tespit edilmeli", result.isReelsDetected)
        assertFalse(result.isStoryVetoed)
    }

    @Test
    fun exploreFullScreenReels_withoutHomeTab_isDetected() {
        val root = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.instagram.android:id/clips_viewer_view_pager",
                    bounds = UiBounds(0, 0, 1080, 2400),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("Keşfet'ten açılan tam ekran Reels tespit edilmeli", result.isReelsDetected)
    }

    @Test
    fun storyWithMusicAndOriginalAudio_withoutStoryId_isNOTClosed() {
        // Kullanıcı hatası senaryosu: Müzikli Story'de alt bar yok ve "Orijinal ses" / "Remix" metni var
        val root = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    text = "Orijinal ses - Sanatçı",
                    bounds = UiBounds(40, 150, 600, 220),
                ),
                FakeUiNode(
                    contentDescription = "Remix",
                    bounds = UiBounds(40, 250, 200, 320),
                ),
                FakeUiNode(
                    text = "Mesaj gönder",
                    bounds = UiBounds(40, 2200, 800, 2350),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertFalse("Müzikli Instagram Story kesinlikle kapatılmamalı", result.isReelsDetected)
        assertTrue("Story Veto tetiklenmeli", result.isStoryVetoed)
    }

    @Test
    fun storySharingAReel_evenWithClipsContainer_isVetoedAcrossMultipleRoots() {
        // Çoklu kök senaryosu: Root 1'de Story yanıt/progress var, Root 2'de paylaşılan clips konteyneri var
        val storyWindowRoot = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.instagram.android:id/story_progress_bar",
                    bounds = UiBounds(20, 80, 1060, 100),
                ),
                FakeUiNode(
                    contentDescription = "Ahmet'in hikayesi",
                    bounds = UiBounds(40, 110, 500, 180),
                ),
            ),
        )
        val overlaySubtreeRoot = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.instagram.android:id/clips_video_container",
                    bounds = UiBounds(100, 400, 980, 1800),
                ),
            ),
        )

        val result = detector.analyzeRoots(
            listOf(storyWindowRoot, overlaySubtreeRoot),
            screenW,
            screenH,
            rules,
        )
        assertFalse("Çoklu kökte Story Veto diğer köklerdeki clips konteynerini ezmeli", result.isReelsDetected)
        assertTrue(result.isStoryVetoed)
    }

    @Test
    fun normalHomeFeed_withInvisibleCachedClips_isNotDetected() {
        val root = FakeUiNode(
            packageName = InstagramDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.instagram.android:id/feed_tab",
                    contentDescription = "Ana Sayfa",
                    isSelected = true,
                    bounds = UiBounds(0, 2200, 200, 2380),
                ),
                FakeUiNode(
                    viewId = "com.instagram.android:id/clips_viewer_container",
                    isVisibleToUser = false,
                    bounds = UiBounds(2000, 0, 3080, 2400),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertFalse("Ana sayfa ekranında görünmeyen eski Clips engelleme tetiklememeli", result.isReelsDetected)
    }
}
