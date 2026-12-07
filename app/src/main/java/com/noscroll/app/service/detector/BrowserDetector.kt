package com.noscroll.app.service.detector

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.noscroll.app.service.core.DetectionOutcome
import com.noscroll.app.service.core.IPlatformDetector
import com.noscroll.app.service.core.rules.RuleEngine
import com.noscroll.app.service.core.tree.AndroidUiNode
import com.noscroll.app.service.core.tree.UiNode
import com.noscroll.app.service.util.collectRootNodes
import com.noscroll.app.service.util.useAndRecycle

/**
 * Chrome, Brave, Samsung Internet, Firefox, Opera, Opera Mini, Mi Browser, Microsoft Edge ve
 * Vivaldi tarayıcılarında URL Bar (Omnibox) ve DOM üzerinden YouTube Web Shorts ve
 * Instagram Web Reels akışlarını tespit edip geri yönlendiren dedektör.
 */
class BrowserDetector : IPlatformDetector {

    companion object {
        private const val TAG = "BrowserDetector"
        const val PLATFORM_ID = "browser"

        private val TARGET_URL_BAR_IDS = listOf(
            "com.android.chrome:id/url_bar",
            "com.android.chrome:id/location_bar",
            "com.android.chrome:id/location_bar_edit_text",
            "com.android.chrome:id/search_box_text",
            "com.android.chrome:id/omnibox_text_field",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.sec.android.app.sbrowser:id/url_bar",
            "com.sec.android.app.sbrowser:id/location_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "org.mozilla.firefox:id/toolbar",
            "org.mozilla.firefox:id/url_bar",
            "com.mi.globalbrowser:id/url_text",
            "com.mi.globalbrowser:id/address_bar",
            "com.opera.browser:id/url_field",
            "com.opera.browser:id/address_bar",
            "com.opera.mini.native:id/url_field",
            "com.brave.browser:id/url_bar",
            "com.brave.browser:id/location_bar",
            "com.microsoft.emmx:id/url_bar",
            "com.microsoft.emmx:id/location_bar",
            "com.vivaldi.browser:id/url_bar",
        )
    }

    override val platformId: String = PLATFORM_ID

    override fun monitoredPackages(): Set<String> = RuleEngine.getBrowserRules().browserPackages

    override fun canHandle(packageName: String): Boolean {
        return RuleEngine.getBrowserRules().browserPackages.contains(packageName)
    }

    @Suppress("DEPRECATION")
    override fun processEvent(event: AccessibilityEvent, service: AccessibilityService): DetectionOutcome {
        val rules = RuleEngine.getBrowserRules()
        val eventPkg = event.packageName?.toString() ?: ""
        val targetBrowserPackage = if (rules.browserPackages.contains(eventPkg)) {
            eventPkg
        } else {
            val activePkg = service.rootInActiveWindow?.useAndRecycle { it.packageName?.toString() } ?: ""
            if (rules.browserPackages.contains(activePkg)) activePkg else ""
        }

        val rawRoots = service.collectRootNodes(event) { pkg ->
            if (targetBrowserPackage.isNotEmpty()) pkg == targetBrowserPackage else rules.browserPackages.contains(pkg)
        }
        if (rawRoots.isEmpty()) return DetectionOutcome.NONE

        val uiRoots = rawRoots.map { AndroidUiNode(it) }
        return try {
            if (analyzeRoots(uiRoots, rules)) {
                Log.i(TAG, "Web Shorts/Reels tespit edildi; tarayıcıda GLOBAL_ACTION_BACK yürütülüyor.")
                val executed = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                DetectionOutcome(shortDetected = true, actionExecuted = executed)
            } else {
                DetectionOutcome.NONE
            }
        } finally {
            for (root in uiRoots) {
                root.recycle()
            }
        }
    }

    internal fun analyzeRoots(
        roots: List<UiNode>,
        rules: RuleEngine.BrowserRules = RuleEngine.getBrowserRules(),
    ): Boolean {
        for (root in roots) {
            if (isBrowserScrollTrapDetected(root, rules)) {
                return true
            }
        }
        return false
    }

    private fun isBrowserScrollTrapDetected(rootNode: UiNode, rules: RuleEngine.BrowserRules): Boolean {
        // 0. Aşama: Kök düğüm metni
        val rootCombined = "${rootNode.text} ${rootNode.contentDescription}"
        if (isWebYouTubeShortsUrl(rootCombined) || isWebInstagramReelsUrl(rootCombined)) {
            return true
        }

        // 1. Aşama: Doğrudan View ID ile URL Bar / Omnibox
        for (targetId in TARGET_URL_BAR_IDS) {
            val matchingNodes = rootNode.findByViewId(targetId)
            if (matchingNodes.isNotEmpty()) {
                try {
                    for (node in matchingNodes) {
                        val combined = "${node.text} ${node.contentDescription}"
                        if (isWebYouTubeShortsUrl(combined) || isWebInstagramReelsUrl(combined)) {
                            return true
                        }
                    }
                } finally {
                    for (node in matchingNodes) node.recycle()
                }
            }
        }

        // 2. Aşama: Doğrudan alan adı araması
        for (domain in rules.domainKeywords) {
            val domainNodes = rootNode.findByText(domain)
            if (domainNodes.isNotEmpty()) {
                try {
                    for (node in domainNodes) {
                        val combined = "${node.text} ${node.contentDescription}"
                        if (isWebYouTubeShortsUrl(combined) || isWebInstagramReelsUrl(combined)) {
                            return true
                        }
                    }
                } finally {
                    for (node in domainNodes) node.recycle()
                }
            }
        }

        // 3. Aşama: Adres çubuğu gizliyken Reels / Shorts başlık göstergeleri
        for (indicator in rules.reelsIndicators) {
            val nodes = rootNode.findByText(indicator)
            if (nodes.isNotEmpty()) {
                try {
                    for (node in nodes) {
                        if (isWebInstagramReelsUrl("${node.text} ${node.contentDescription}")) {
                            return true
                        }
                    }
                } finally {
                    for (node in nodes) node.recycle()
                }
            }
        }

        for (indicator in rules.shortsIndicators) {
            val nodes = rootNode.findByText(indicator)
            if (nodes.isNotEmpty()) {
                try {
                    for (node in nodes) {
                        if (isWebYouTubeShortsUrl("${node.text} ${node.contentDescription}")) {
                            return true
                        }
                    }
                } finally {
                    for (node in nodes) node.recycle()
                }
            }
        }

        // 4. Aşama: Seçili "reels" düğümü + instagram alan adı doğrulaması
        val reelsNodes = rootNode.findByText("reels")
        if (reelsNodes.isNotEmpty()) {
            try {
                for (node in reelsNodes) {
                    val combined = "${node.text} ${node.contentDescription}"
                    if (isWebInstagramReelsUrl(combined)) return true

                    if (node.isSelected || node.viewId.lowercase().contains("reel")) {
                        val domainCheck = rootNode.findByText("instagram")
                        val isInstagram = domainCheck.isNotEmpty()
                        for (dn in domainCheck) dn.recycle()
                        if (isInstagram) return true
                    }
                }
            } finally {
                for (node in reelsNodes) node.recycle()
            }
        }

        return false
    }

    internal fun isWebYouTubeShortsUrl(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase()
        val hasYouTube = lower.contains("youtube.com") || lower.contains("youtu.be") || lower.contains("youtube")
        val hasShortsPath = lower.contains("/shorts") || lower.contains("shorts - youtube") || lower.contains("shorts • youtube")
        return hasYouTube && hasShortsPath
    }

    /**
     * Instagram web: ÇOĞUL "/reels" (Reels sekmesi / sonsuz akış) engellenir; TEKİL "/reel/{id}"
     * (bilerek açılan tek bir reel gönderisi) sonsuz akış olmadığından engellenMEZ (kullanıcı tercihi).
     * "/reels" içinde "/reel" de geçtiği için önce çoğul akış yolu ayırt edilir.
     */
    internal fun isWebInstagramReelsUrl(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase()

        val isReelsFeedPath = lower.contains("/reels")
        val isSingleReelPostPath = !isReelsFeedPath && lower.contains("/reel/")
        if (isSingleReelPostPath) {
            // Tek bir reel gönderisi (permalink) → sonsuz akış değil, izin ver.
            return false
        }

        if (isReelsFeedPath && (lower.contains("instagram") || lower.contains("makaralar"))) {
            return true
        }

        val hasInstagram = lower.contains("instagram.com") || lower.contains("instagram")
        val hasReelsFeedHint = lower.contains("reels •") || lower.contains("• reels") ||
                lower.contains("instagram reels") || lower.contains("makaralar videosu")
        if (hasInstagram && hasReelsFeedHint) {
            return true
        }

        return lower.contains("reels videosu") ||
                lower.contains("reels video") ||
                lower.contains("watch reels") ||
                lower.contains("reels izle") ||
                lower.contains("reels player") ||
                lower.contains("makaralar videosu")
    }
}
