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
 * TikTok (Musical.ly & TikTok Global/Trill) dikey video akışlarını ortak NodeTreeScanner
 * üzerinden hafif BFS ile tespit edip engelleyen platform dedektörü.
 */
class TikTokDetector : IPlatformDetector {

    companion object {
        private const val TAG = "TikTokDetector"
        const val PLATFORM_ID = "tiktok"
        private const val MAX_BFS_DEPTH = 8
        private const val MAX_TOTAL_NODES = 180
    }

    data class TikTokScanResult(
        val isTikTokFeedDetected: Boolean,
        val closeButtonNode: UiNode?,
    ) {
        fun recycleNodes() {
            closeButtonNode?.recycle()
        }
    }

    override val platformId: String = PLATFORM_ID

    override fun monitoredPackages(): Set<String> = RuleEngine.getTikTokRules().packageNames

    override fun canHandle(packageName: String): Boolean {
        return RuleEngine.getTikTokRules().packageNames.contains(packageName)
    }

    @Suppress("DEPRECATION")
    override fun processEvent(event: AccessibilityEvent, service: AccessibilityService): DetectionOutcome {
        val rules = RuleEngine.getTikTokRules()
        val rawRoots = service.collectRootNodes(event) { pkg -> rules.packageNames.contains(pkg) }
        if (rawRoots.isEmpty()) return DetectionOutcome.NONE

        val uiRoots = rawRoots.map { AndroidUiNode(it) }
        val metrics = service.resources.displayMetrics
        var result: TikTokScanResult? = null

        return try {
            result = analyzeRoots(
                roots = uiRoots,
                screenWidth = metrics.widthPixels,
                screenHeight = metrics.heightPixels,
                rules = rules,
            )

            if (!result.isTikTokFeedDetected) {
                DetectionOutcome.NONE
            } else {
                Log.i(TAG, "TikTok dikey video akışı tespit edildi; tahliye yürütülüyor.")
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

    internal fun analyzeRoots(
        roots: List<UiNode>,
        screenWidth: Int,
        screenHeight: Int,
        rules: RuleEngine.TikTokRules = RuleEngine.getTikTokRules(),
    ): TikTokScanResult {
        var isFeedContainerDetected = false
        var isFeedTabSelected = false
        var closeButton: UiNode? = null

        for (root in roots) {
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

                if (!isFeedContainerDetected) {
                    if (rules.containerPatterns.any { viewId.contains(it) || className.contains(it) }) {
                        isFeedContainerDetected = true
                    }
                }

                if (!isFeedTabSelected) {
                    val matchesTab = rules.tabIdentifiers.any { contentDesc.contains(it) || text.contains(it) }
                    if (matchesTab && (current.isSelected || viewId.contains("tab"))) {
                        isFeedTabSelected = true
                    }
                }

                if (closeButton == null) {
                    val matchesClose = rules.closeButtonIdentifiers.any { contentDesc.contains(it) || text.contains(it) }
                    if (matchesClose || viewId.contains("close") || viewId.contains("back")) {
                        closeButton = current.retainCopy()
                    }
                }

                true
            }
        }

        return TikTokScanResult(
            isTikTokFeedDetected = isFeedContainerDetected || isFeedTabSelected,
            closeButtonNode = closeButton,
        )
    }

    private fun executeDismissAction(result: TikTokScanResult, service: AccessibilityService): Boolean {
        var actionExecuted = false
        if (result.closeButtonNode != null) {
            actionExecuted = result.closeButtonNode.performClick()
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
