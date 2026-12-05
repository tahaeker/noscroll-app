package com.noscroll.app.service.detector

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.noscroll.app.service.core.DetectionOutcome
import com.noscroll.app.service.core.IPlatformDetector
import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.AndroidUiNode
import com.noscroll.app.service.core.tree.NodeTreeScanner
import com.noscroll.app.service.core.tree.UiNode
import com.noscroll.app.service.util.collectRootNodes
import com.noscroll.app.service.util.useAndRecycle

/**
 * Instagram Reels tespit ve tahliye dedektörü.
 *
 * Kritik İyileştirmeler:
 * - Çoklu Kök Global Story Veto: Tüm kökler birleştirilerek taranır; herhangi bir görünür
 *   Story (Hikaye) sinyali ("Mesaj gönder", story_progress_bar, reel_viewer vb.) varsa Reels engellemesi
 *   kesin olarak veto edilir.
 * - Müzikli/Remix etiketli Story'lerin yanlış kapanmasına yol açan geniş "orijinal ses" / "remix"
 *   tetiklemesi kaldırılmıştır.
 * - Ortak NodeTreeScanner ile sızıntısız ve gerçek budamalı BFS taraması yapar.
 */
class InstagramDetector : IPlatformDetector {

    companion object {
        private const val TAG = "InstagramDetector"
        const val PLATFORM_ID = "instagram"
        const val PACKAGE_NAME = "com.instagram.android"

        private const val MAX_BFS_DEPTH = 15
        private const val MAX_TOTAL_NODES = 250

        private val DIRECT_CLIPS_VIEW_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_viewer_container",
            "com.instagram.android:id/clips_item_container",
            "com.instagram.android:id/clips_swipe_refresh_layout",
        )

        private val DIRECT_STORY_VIEW_IDS = listOf(
            "com.instagram.android:id/reel_viewer_root",
            "com.instagram.android:id/reel_viewer_container",
            "com.instagram.android:id/reel_viewer_view_pager",
            "com.instagram.android:id/reel_viewer_texture_view",
            "com.instagram.android:id/viewer_media_view_root",
            "com.instagram.android:id/reel_viewer_progress_bar",
            "com.instagram.android:id/story_progress_bar",
            "com.instagram.android:id/reel_viewer_header",
            "com.instagram.android:id/reel_viewer_title",
            "com.instagram.android:id/story_viewer_root",
            "com.instagram.android:id/message_composer_edit_text",
            "com.instagram.android:id/reel_viewer_message_composer",
            "com.instagram.android:id/toolbar_like_button",
        )
    }

    data class InstagramScanResult(
        val isReelsDetected: Boolean,
        val isStoryVetoed: Boolean,
        val homeButtonNode: UiNode?,
        val backButtonNode: UiNode?,
    ) {
        fun recycleNodes() {
            homeButtonNode?.recycle()
            backButtonNode?.recycle()
        }
    }

    override val platformId: String = PLATFORM_ID

    override fun monitoredPackages(): Set<String> = setOf(RuleEngine.getInstagramRules().packageName)

    override fun canHandle(packageName: String): Boolean {
        return packageName == RuleEngine.getInstagramRules().packageName || packageName == PACKAGE_NAME
    }

    @Suppress("DEPRECATION")
    override fun processEvent(event: AccessibilityEvent, service: AccessibilityService): DetectionOutcome {
        val rawRoots = service.collectRootNodes(event) { canHandle(it) }
        if (rawRoots.isEmpty()) return DetectionOutcome.NONE

        val uiRoots = rawRoots.map { AndroidUiNode(it) }
        val metrics = service.resources.displayMetrics
        var result: InstagramScanResult? = null

        return try {
            result = analyzeRoots(
                roots = uiRoots,
                screenWidth = metrics.widthPixels,
                screenHeight = metrics.heightPixels,
                rules = RuleEngine.getInstagramRules(),
            )

            if (!result.isReelsDetected) {
                DetectionOutcome.NONE
            } else {
                Log.i(TAG, "Instagram Reels tespit edildi; tahliye aksiyonu yürütülüyor.")
                val executed = executeDismissAction(result, service)
                DetectionOutcome(shortDetected = true, actionExecuted = executed)
            }
        } finally {
            result?.recycleNodes()
            for (root in uiRoots) {
                root.recycle()
            }
        }
    }

    /**
     * Saf-Kotlin analiz motoru (JUnit testleri tarafından doğrudan çağrılır).
     * Tüm köklerdeki sinyalleri tek bir kararda birleştirir; görünür herhangi bir Story sinyali
     * diğer köklerdeki Reels eşleşmelerini dahi kesin olarak veto eder.
     */
    internal fun analyzeRoots(
        roots: List<UiNode>,
        screenWidth: Int,
        screenHeight: Int,
        rules: RuleEngine.InstagramRules = RuleEngine.getInstagramRules(),
    ): InstagramScanResult {
        var isStoryViewerActive = false
        var isFullScreenReelsContainer = false
        var isReelsTabSelected = false
        var isStrictReelsMetadataPresent = false
        var isHomeTabSelected = false

        var homeButton: UiNode? = null
        var backButton: UiNode? = null

        val storyVetoPatterns = rules.storyVetoPatterns
        val storyTextVetoes = rules.storyTextVetoIdentifiers
        val containerPatterns = rules.containerPatterns
        val strictMetadata = rules.metadataIdentifiers

        for (root in roots) {
            // Faz 1: O(1) Görünür Doğrudan View ID Kontrolleri
            if (!isStoryViewerActive && hasVisibleViewId(root, DIRECT_STORY_VIEW_IDS, screenWidth, screenHeight)) {
                isStoryViewerActive = true
            }
            if (!isFullScreenReelsContainer && hasVisibleViewId(root, DIRECT_CLIPS_VIEW_IDS, screenWidth, screenHeight)) {
                isFullScreenReelsContainer = true
            }

            // Faz 2: Sızıntısız ve Gerçek Budamalı BFS Taraması
            NodeTreeScanner.scanBfs(
                root = root,
                maxDepth = MAX_BFS_DEPTH,
                maxNodes = MAX_TOTAL_NODES,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                pruneInvisible = true,
            ) { current, _, isVisible ->
                if (!isVisible) return@scanBfs true

                val viewId = current.viewId.lowercase()
                val contentDesc = current.contentDescription.lowercase()
                val text = current.text.lowercase()
                val className = current.className.lowercase()

                // 0. Güçlü Story Veto Kontrolü (ID + Class + Hikaye Yanıt/Başlık Metinleri)
                if (!isStoryViewerActive) {
                    val matchesStoryId = storyVetoPatterns.any { pattern ->
                        // reel_tray ana sayfa hikaye şerididir, tek başına viewer sayılmaz
                        pattern != "reel_tray" && (viewId.contains(pattern) || className.contains(pattern))
                    }
                    val matchesStoryText = storyTextVetoes.any { keyword ->
                        contentDesc.contains(keyword) || text.contains(keyword)
                    }
                    if (matchesStoryId || matchesStoryText) {
                        isStoryViewerActive = true
                    }
                }

                // 1. Alt Menü: Reels Sekmesi Seçili mi?
                if (!isReelsTabSelected && isReelsTabSelectedNode(current, viewId, contentDesc, text, rules)) {
                    isReelsTabSelected = true
                }

                // 2. Alt Menü: Ana Sayfa Sekmesi Seçili mi?
                if (!isHomeTabSelected && isHomeTabSelectedNode(current, viewId, contentDesc, text, rules)) {
                    isHomeTabSelected = true
                }

                // 3. Tam Ekran Clips / Reels Konteyneri
                if (!isFullScreenReelsContainer) {
                    if (containerPatterns.any { pattern -> viewId.contains(pattern) || className.contains(pattern) }) {
                        isFullScreenReelsContainer = true
                    }
                }

                // 4. Sadece Reels'e özgü daraltılmış metadata (Story'lerde çıkmayan ifadeler)
                if (!isStrictReelsMetadataPresent) {
                    if (strictMetadata.any { keyword -> contentDesc.contains(keyword) || text.contains(keyword) }) {
                        isStrictReelsMetadataPresent = true
                    }
                }

                // 5. Tahliye Buton Adayları
                if (homeButton == null && isHomeButtonNode(viewId, contentDesc, text, rules)) {
                    homeButton = current.retainCopy()
                }
                if (backButton == null && isBackButtonNode(viewId, contentDesc, rules)) {
                    backButton = current.retainCopy()
                }

                true
            }
        }

        val isReelsDetected = when {
            isStoryViewerActive -> {
                Log.d(TAG, "Story Veto aktif: Instagram Hikaye ekranı korundu.")
                false
            }
            isReelsTabSelected -> true
            (isFullScreenReelsContainer || isStrictReelsMetadataPresent) && !isHomeTabSelected -> true
            else -> false
        }

        return InstagramScanResult(
            isReelsDetected = isReelsDetected,
            isStoryVetoed = isStoryViewerActive,
            homeButtonNode = homeButton,
            backButtonNode = backButton,
        )
    }

    private fun hasVisibleViewId(
        root: UiNode,
        ids: List<String>,
        screenWidth: Int,
        screenHeight: Int,
    ): Boolean {
        for (id in ids) {
            val nodes = root.findByViewId(id)
            if (nodes.isNotEmpty()) {
                var visibleFound = false
                for (n in nodes) {
                    if (!visibleFound && (n.isVisibleToUser || n.bounds.isOnScreen(screenWidth, screenHeight))) {
                        visibleFound = true
                    }
                    n.recycle()
                }
                if (visibleFound) return true
            }
        }
        return false
    }

    private fun isReelsTabSelectedNode(
        node: UiNode,
        viewId: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.InstagramRules,
    ): Boolean {
        val matchesText = rules.reelsTabIdentifiers.any { kw ->
            contentDesc.contains(kw) || text.contains(kw)
        }
        val matchesId = viewId.contains("reels_tab") || viewId.contains("clips_tab")
        if (!matchesText && !matchesId) return false

        if (contentDesc.contains("seçildi") || contentDesc.contains("selected") ||
            text.contains("seçildi") || text.contains("selected")
        ) {
            return true
        }
        return NodeTreeScanner.isNodeOrAncestorSelected(node, maxParentDepth = 3)
    }

    private fun isHomeTabSelectedNode(
        node: UiNode,
        viewId: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.InstagramRules,
    ): Boolean {
        if (!isHomeButtonNode(viewId, contentDesc, text, rules)) return false
        if (contentDesc.contains("seçildi") || contentDesc.contains("selected") ||
            text.contains("seçildi") || text.contains("selected")
        ) {
            return true
        }
        return NodeTreeScanner.isNodeOrAncestorSelected(node, maxParentDepth = 3)
    }

    private fun isHomeButtonNode(
        viewId: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.InstagramRules,
    ): Boolean {
        val matchesDesc = rules.homeTabIdentifiers.any { kw ->
            contentDesc.contains(kw) || text.contains(kw)
        }
        return matchesDesc || viewId.contains("feed_tab") || viewId.contains("home_tab")
    }

    private fun isBackButtonNode(
        viewId: String,
        contentDesc: String,
        rules: RuleEngine.InstagramRules,
    ): Boolean {
        val matchesDesc = rules.backButtonIdentifiers.any { kw -> contentDesc.contains(kw) }
        return matchesDesc || viewId.contains("action_bar_button_back") || viewId.contains("back_button")
    }

    @Suppress("DEPRECATION")
    private fun executeDismissAction(result: InstagramScanResult, service: AccessibilityService): Boolean {
        var actionExecuted = false

        // 1. Alt Menü Ana Sayfa
        if (result.homeButtonNode != null) {
            actionExecuted = result.homeButtonNode.performClick()
        }

        // 2. Geri / Kapat Butonu
        if (!actionExecuted && result.backButtonNode != null) {
            actionExecuted = result.backButtonNode.performClick()
        }

        if (actionExecuted) return true

        // Global aksiyon öncesi aktif pencerenin hâlâ Instagram olduğunu doğrula
        val activePackage = try {
            service.rootInActiveWindow?.useAndRecycle { it.packageName?.toString() }
        } catch (_: Exception) {
            null
        }
        if (activePackage != null && !canHandle(activePackage)) {
            return false
        }

        // 3. Sistem Geri Tuşu
        actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)

        // 4. Son Çare
        if (!actionExecuted) {
            actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        }
        return actionExecuted
    }
}
