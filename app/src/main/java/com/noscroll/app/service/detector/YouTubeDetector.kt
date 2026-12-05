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

/**
 * YouTube Shorts tespit ve tahliye dedektörü.
 *
 * Kritik İyileştirmeler:
 * - 4-tık yarış durumuna ve başlığında "shorts" geçen normal videoların kapanmasına yol açan
 *   kör TYPE_VIEW_CLICKED geri tuşu kaldırılmıştır.
 * - Kırık budama koşulu (|| current.childCount > 0) kaldırılıp gerçek NodeTreeScanner budamasına geçilmiştir.
 * - YouTube Litho/Elements sürümlerinde XML View ID'leri olmasa dahi sağ dikey aksiyon sütunu
 *   (Beğen/Beğenme/Yorum/Paylaş/Remiks) geometrik küme analiziyle Shorts tespiti yapılır;
 *   normal uzun video oynatıcı (watch_player) kesin öncelikle korunur.
 */
class YouTubeDetector : IPlatformDetector {

    companion object {
        private const val TAG = "YouTubeDetector"
        const val PLATFORM_ID = "youtube"
        const val PACKAGE_NAME = "com.google.android.youtube"

        private const val MAX_BFS_DEPTH = 18
        private const val MAX_TOTAL_NODES = 350

        private val DIRECT_SHORTS_VIEW_IDS = listOf(
            "com.google.android.youtube:id/reel_player",
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_watch_fragment",
            "com.google.android.youtube:id/reel_watch_player",
            "com.google.android.youtube:id/reel_video_view",
            "com.google.android.youtube:id/shorts_container",
            "com.google.android.youtube:id/shorts_player",
            "com.google.android.youtube:id/shorts_player_view",
            "com.google.android.youtube:id/shorts_reel_recycler",
            "com.google.android.youtube:id/reel_like_button",
            "com.google.android.youtube:id/reel_dislike_button",
            "com.google.android.youtube:id/reel_comment_button",
            "com.google.android.youtube:id/reel_remix_button",
            "com.google.android.youtube:id/reel_channel_title",
            "com.google.android.youtube:id/reel_pivot_button",
            "com.google.android.youtube:id/reel_sound_by_artist",
            "com.google.android.youtube:id/reel_player_page_item",
            "com.google.android.youtube:id/reel_swipe_layout",
            "com.google.android.youtube:id/reel_pager",
            "com.google.android.youtube:id/reel_player_overlay",
        )

        // Sadece Shorts oynatıcıda bulunan kesin metin/açıklama kalıpları
        private val EXPLICIT_SHORTS_LABELS = listOf(
            "shorts oynatıcı",
            "shorts player",
            "shorts'u beğen",
            "shorts videosunu beğen",
            "like this short",
            "dislike this short",
            "shorts remix",
            "shorts'u remixle",
            "bu sesi kullan",
            "use this sound",
        )
    }

    data class YouTubeScanResult(
        val isShortsDetected: Boolean,
        val isFullScreenShorts: Boolean,
        val isShortsTabSelected: Boolean,
        val homeButtonNode: UiNode?,
        val backButtonNode: UiNode?,
    ) {
        fun recycleNodes() {
            homeButtonNode?.recycle()
            backButtonNode?.recycle()
        }
    }

    override val platformId: String = PLATFORM_ID

    override fun monitoredPackages(): Set<String> = setOf(RuleEngine.getYouTubeRules().packageName)

    override fun canHandle(packageName: String): Boolean {
        val configured = RuleEngine.getYouTubeRules().packageName
        return packageName == configured || packageName == PACKAGE_NAME || packageName.endsWith(".youtube")
    }

    @Suppress("DEPRECATION")
    override fun processEvent(event: AccessibilityEvent, service: AccessibilityService): DetectionOutcome {
        val rawRoots = service.collectRootNodes(event) { canHandle(it) }
        if (rawRoots.isEmpty()) return DetectionOutcome.NONE

        val uiRoots = rawRoots.map { AndroidUiNode(it) }
        val metrics = service.resources.displayMetrics
        var result: YouTubeScanResult? = null

        return try {
            result = analyzeRoots(
                roots = uiRoots,
                screenWidth = metrics.widthPixels,
                screenHeight = metrics.heightPixels,
                rules = RuleEngine.getYouTubeRules(),
            )

            if (!result.isShortsDetected) {
                DetectionOutcome.NONE
            } else {
                Log.i(TAG, "YouTube Shorts tespit edildi; tahliye aksiyonu yürütülüyor.")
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
     * Saf-Kotlin YouTube Shorts analiz motoru (JUnit testleri ile doğrudan doğrulanabilir).
     */
    internal fun analyzeRoots(
        roots: List<UiNode>,
        screenWidth: Int,
        screenHeight: Int,
        rules: RuleEngine.YouTubeRules = RuleEngine.getYouTubeRules(),
    ): YouTubeScanResult {
        var isStrictShortsContainer = false
        var isShortsTabSelected = false
        var isNormalWatchPlayer = false
        val rightEdgeActionSignals = HashSet<String>()

        var homeButton: UiNode? = null
        var backButton: UiNode? = null

        val rightEdgeThreshold = if (screenWidth > 0) (screenWidth * 0.65f).toInt() else Int.MAX_VALUE

        for (root in roots) {
            // Faz 1: O(1) Görünür Doğrudan Shorts View ID Sorgusu
            if (!isStrictShortsContainer && hasVisibleViewId(root, DIRECT_SHORTS_VIEW_IDS, screenWidth, screenHeight)) {
                isStrictShortsContainer = true
            }

            // Faz 2: Gerçek Budamalı BFS Taraması (Litho/Elements + Normal Video + Butonlar)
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

                // 1. Kesin Shorts Konteyner / Kesin Shorts Etiketi
                if (!isStrictShortsContainer && isStrictShortsNode(viewId, className, contentDesc, text, rules)) {
                    isStrictShortsContainer = true
                }

                // 2. Alt Menü Shorts Sekmesi Seçili mi?
                if (!isShortsTabSelected && isShortsTabSelectedNode(current, viewId, contentDesc, text, rules)) {
                    isShortsTabSelected = true
                }

                // 3. Normal Uzun Video Oynatıcısı
                if (!isNormalWatchPlayer && isNormalWatchView(viewId, rules)) {
                    isNormalWatchPlayer = true
                }

                // 4. Litho / Elements ID'siz Shorts Sağ Kenar Dikey Aksiyon Kümesi Tespiti
                if (screenWidth > 0 && current.bounds.left >= rightEdgeThreshold && current.bounds.width > 0) {
                    classifyRightEdgeShortsAction(contentDesc, text)?.let { category ->
                        rightEdgeActionSignals.add(category)
                    }
                }

                // 5. Tahliye Adayları
                if (homeButton == null && isHomeButtonNode(viewId, contentDesc, text, rules)) {
                    homeButton = current.retainCopy()
                }
                if (backButton == null && isBackButtonNode(viewId, contentDesc, rules)) {
                    backButton = current.retainCopy()
                }

                true
            }
        }

        // Litho ID'siz Shorts: Sağ kenarda en az 3 ayrı Shorts aksiyonu (Beğen/Beğenme/Yorum/Paylaş/Remiks)
        // ve normal video oynatıcı yok.
        val isLithoShortsDetected = !isNormalWatchPlayer && rightEdgeActionSignals.size >= 3

        val isShortsDetected = when {
            isStrictShortsContainer || isShortsTabSelected -> true
            isNormalWatchPlayer -> false
            isLithoShortsDetected -> true
            else -> false
        }

        return YouTubeScanResult(
            isShortsDetected = isShortsDetected,
            isFullScreenShorts = isStrictShortsContainer || isLithoShortsDetected,
            isShortsTabSelected = isShortsTabSelected,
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

    private fun isStrictShortsNode(
        viewId: String,
        className: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.YouTubeRules,
    ): Boolean {
        if (viewId.isNotEmpty() && rules.reelContainerPatterns.any { viewId.contains(it) }) {
            return true
        }
        if (className.isNotEmpty() && (className.contains("reel") || className.contains("shorts"))) {
            return true
        }
        return EXPLICIT_SHORTS_LABELS.any { label ->
            contentDesc.contains(label) || text.contains(label)
        }
    }

    private fun classifyRightEdgeShortsAction(contentDesc: String, text: String): String? {
        val combined = "$contentDesc $text"
        if (combined.isBlank()) return null

        return when {
            combined.contains("beğenme") || combined.contains("dislike") -> "dislike"
            combined.contains("beğen") || combined.contains("like") -> "like"
            combined.contains("yorum") || combined.contains("comment") -> "comment"
            combined.contains("paylaş") || combined.contains("share") -> "share"
            combined.contains("remiks") || combined.contains("remix") ||
                    combined.contains("orijinal ses") || combined.contains("original sound") ||
                    combined.contains("sesi kullan") || combined.contains("use sound") -> "remix"
            else -> null
        }
    }

    private fun isNormalWatchView(viewId: String, rules: RuleEngine.YouTubeRules): Boolean {
        if (viewId.isEmpty()) return false
        return rules.normalWatchViewPatterns.any { viewId.contains(it) }
    }

    private fun isShortsTabSelectedNode(
        node: UiNode,
        viewId: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.YouTubeRules,
    ): Boolean {
        val matchesTabText = rules.shortsTabIdentifiers.any { kw ->
            contentDesc == kw || text == kw ||
                    contentDesc.startsWith("$kw,") || contentDesc.contains("$kw sekme") ||
                    contentDesc.contains("$kw tab")
        }
        val matchesTabId = viewId.contains("pivot_shorts") || viewId.contains("tab_shorts") || viewId.contains("shorts_tab")
        if (!matchesTabText && !matchesTabId) return false

        if (contentDesc.contains("seçildi") || contentDesc.contains("selected") ||
            text.contains("seçildi") || text.contains("selected")
        ) {
            return true
        }
        return NodeTreeScanner.isNodeOrAncestorSelected(node, maxParentDepth = 4)
    }

    private fun isHomeButtonNode(
        viewId: String,
        contentDesc: String,
        text: String,
        rules: RuleEngine.YouTubeRules,
    ): Boolean {
        val matchesText = rules.homeButtonIdentifiers.any { kw ->
            contentDesc.startsWith(kw) || text.startsWith(kw)
        }
        return matchesText || viewId.endsWith("pivot_home") || viewId.contains("tab_home") || viewId.contains("menu_item_home")
    }

    private fun isBackButtonNode(
        viewId: String,
        contentDesc: String,
        rules: RuleEngine.YouTubeRules,
    ): Boolean {
        val matchesDesc = rules.backButtonIdentifiers.any { kw -> contentDesc.contains(kw) }
        return matchesDesc || viewId.endsWith("up_button") || viewId.contains("action_bar_back") || viewId.contains("back_button")
    }

    private fun executeDismissAction(result: YouTubeScanResult, service: AccessibilityService): Boolean {
        var actionExecuted = false

        if (result.isFullScreenShorts) {
            if (result.backButtonNode != null) {
                actionExecuted = result.backButtonNode.performClick()
            }
            if (!actionExecuted) {
                actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
        }

        if (!actionExecuted && result.isShortsTabSelected) {
            if (result.homeButtonNode != null) {
                actionExecuted = result.homeButtonNode.performClick()
            }
            if (!actionExecuted) {
                actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
        }

        if (!actionExecuted) {
            actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        }

        if (!actionExecuted) {
            actionExecuted = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        }

        return actionExecuted
    }
}
