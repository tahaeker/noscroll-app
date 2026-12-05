package com.noscroll.app.service.core

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Belirli bir platform veya uygulama türünde (YouTube, Instagram, Tarayıcılar, TikTok vb.)
 * dikey kısa video (Shorts/Reels) akışlarını tespit eden ve tahliye aksiyonu yürüten
 * strateji arayüzü (Strategy Pattern).
 */
interface IPlatformDetector {
    /**
     * Platformun benzersiz kimliği (örn: "youtube", "instagram", "browser", "tiktok")
     */
    val platformId: String

    /**
     * Android OS seviyesinde dinlenecek paket adları (dinamik serviceInfo.packageNames için).
     */
    fun monitoredPackages(): Set<String>

    /**
     * Bu dedektörün verilen paket adına sahip uygulamayı işleyip işleyemeyeceğini belirtir.
     */
    fun canHandle(packageName: String): Boolean

    /**
     * İlgili platform için gelen erişilebilirlik olayını analiz eder ve gerekiyorsa çıkış aksiyonu yürütür.
     */
    fun processEvent(event: AccessibilityEvent, service: AccessibilityService): DetectionOutcome
}

data class DetectionOutcome(
    val shortDetected: Boolean,
    val actionExecuted: Boolean,
) {
    companion object {
        val NONE = DetectionOutcome(shortDetected = false, actionExecuted = false)
    }
}
