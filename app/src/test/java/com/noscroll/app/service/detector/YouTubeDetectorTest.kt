package com.noscroll.app.service.detector

import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.FakeUiNode
import com.noscroll.app.service.core.tree.UiBounds
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeDetectorTest {

    private val detector = YouTubeDetector()
    private val rules = RuleEngine.DEFAULT_YOUTUBE_RULES
    private val screenW = 1080
    private val screenH = 2400

    @Test
    fun legacyReelPlayerViewId_isDetected() {
        val root = FakeUiNode(
            packageName = YouTubeDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.google.android.youtube:id/reel_player",
                    bounds = UiBounds(0, 0, 1080, 2400),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("Klasik reel_player ID'li Shorts tespit edilmeli", result.isShortsDetected)
    }

    @Test
    fun modernLithoShorts_withoutViewIds_isDetectedByRightEdgeActionCluster() {
        // Modern YouTube Litho: XML View ID yok, sağ kenarda Beğen/Beğenme/Yorum/Paylaş/Remiks sütunu var
        val root = FakeUiNode(
            packageName = YouTubeDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    contentDescription = "Beğen",
                    bounds = UiBounds(920, 1200, 1050, 1320),
                ),
                FakeUiNode(
                    contentDescription = "Beğenme",
                    bounds = UiBounds(920, 1360, 1050, 1480),
                ),
                FakeUiNode(
                    contentDescription = "Yorumlar",
                    bounds = UiBounds(920, 1520, 1050, 1640),
                ),
                FakeUiNode(
                    contentDescription = "Remiks",
                    bounds = UiBounds(920, 1680, 1050, 1800),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("View ID'siz Litho Shorts sağ kenar kümesiyle tespit edilmeli", result.isShortsDetected)
        assertTrue(result.isFullScreenShorts)
    }

    @Test
    fun normalLongVideo_withRemixButtonAndShortsInTitle_isNotBlocked() {
        // Normal uzun video: watch_player var, başlıkta "Shorts" geçiyor ve yatay bar'da Remiks var
        val root = FakeUiNode(
            packageName = YouTubeDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.google.android.youtube:id/watch_player",
                    bounds = UiBounds(0, 80, 1080, 700),
                ),
                FakeUiNode(
                    text = "YouTube Shorts Nasıl Yapılır - Tam Rehber",
                    bounds = UiBounds(40, 740, 1040, 820),
                ),
                FakeUiNode(
                    contentDescription = "Beğen",
                    bounds = UiBounds(40, 900, 200, 980),
                ),
                FakeUiNode(
                    contentDescription = "Beğenme",
                    bounds = UiBounds(210, 900, 350, 980),
                ),
                FakeUiNode(
                    contentDescription = "Paylaş",
                    bounds = UiBounds(360, 900, 520, 980),
                ),
                FakeUiNode(
                    contentDescription = "Remiks",
                    bounds = UiBounds(760, 900, 960, 980),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertFalse("Normal uzun video (başlığında Shorts ve Remiks butonu olsa bile) engellenmemeli", result.isShortsDetected)
    }

    @Test
    fun offScreenInvisibleNodes_arePrunedSoVisibleShortsIsStillFound() {
        // Önceki kodda 400 görünmeyen düğüm 350 kotasını tüketip görünür Shorts'u kaçırıyordu
        val hiddenChildren = (1..400).map { idx ->
            FakeUiNode(
                text = "hidden_$idx",
                isVisibleToUser = false,
                bounds = UiBounds(-500, -500, -100, -100),
            )
        }
        val hiddenContainer = FakeUiNode(
            isVisibleToUser = false,
            bounds = UiBounds(-500, -500, -100, -100),
            children = listOf(
                FakeUiNode(
                    isVisibleToUser = false,
                    bounds = UiBounds(-500, -500, -100, -100),
                    children = listOf(
                        FakeUiNode(
                            isVisibleToUser = false,
                            bounds = UiBounds(-500, -500, -100, -100),
                            children = hiddenChildren,
                        ),
                    ),
                ),
            ),
        )
        val visibleShorts = FakeUiNode(
            contentDescription = "Shorts oynatıcı",
            isVisibleToUser = true,
            bounds = UiBounds(0, 0, 1080, 2400),
        )

        val root = FakeUiNode(
            packageName = YouTubeDetector.PACKAGE_NAME,
            children = listOf(hiddenContainer, visibleShorts),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("Görünmeyen alt ağaç budandığı için görünür Shorts bulunmalı", result.isShortsDetected)
    }

    @Test
    fun shortsTabSelected_isDetected() {
        val root = FakeUiNode(
            packageName = YouTubeDetector.PACKAGE_NAME,
            children = listOf(
                FakeUiNode(
                    viewId = "com.google.android.youtube:id/pivot_shorts",
                    contentDescription = "Shorts",
                    isSelected = true,
                    bounds = UiBounds(250, 2200, 450, 2380),
                ),
            ),
        )

        val result = detector.analyzeRoots(listOf(root), screenW, screenH, rules)
        assertTrue("Seçili Shorts sekmesi tespit edilmeli", result.isShortsDetected)
        assertTrue(result.isShortsTabSelected)
    }
}
