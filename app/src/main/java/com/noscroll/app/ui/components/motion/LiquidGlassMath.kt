package com.noscroll.app.ui.components.motion

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Liquid Glass cam-lens konum, esneme (squash & stretch) ve metin yakınlık matematiği.
 * Saf Kotlin olduğu için JUnit birim testleriyle %100 doğrulanır.
 */
object LiquidGlassMath {

    /**
     * Pager sayfa indeksi ve parmak sürükleme kesrini [0, pageCount - 1] aralığında
     * kesintisiz konuma dönüştürür (1:1 frame-scrub).
     */
    fun computeContinuousPosition(
        currentPage: Int,
        pageOffsetFraction: Float,
        pageCount: Int,
    ): Float {
        if (pageCount <= 1) return 0f
        val maxPos = (pageCount - 1).toFloat()
        return (currentPage.toFloat() + pageOffsetFraction).coerceIn(0f, maxPos)
    }

    /**
     * Sürükleme ortasında (|offset| = 0.5) cam lensin yatay sıvı esneme katsayısını hesaplar.
     * Durgun halde 1.0f, geçiş zirvesinde ~1.16f değerine pürüzsüz ulaşır.
     */
    fun computeLiquidStretchX(
        pageOffsetFraction: Float,
        reducedMotion: Boolean = false,
    ): Float {
        if (reducedMotion) return 1f
        val normalized = abs(pageOffsetFraction).coerceIn(0f, 1f)
        val bell = sin(normalized * PI).toFloat()
        return 1f + 0.16f * bell
    }

    /**
     * Yatay sıvı esneme sırasında hacim hissini korumak için hafif dikey daralma (squash).
     */
    fun computeLiquidStretchY(
        pageOffsetFraction: Float,
        reducedMotion: Boolean = false,
    ): Float {
        if (reducedMotion) return 1f
        val normalized = abs(pageOffsetFraction).coerceIn(0f, 1f)
        val bell = sin(normalized * PI).toFloat()
        return 1f - 0.055f * bell
    }

    /**
     * Cam lensin ilgili sekmeye yakınlığını [0f, 1f] döndürür (sürekli metin rengi & büyüme için).
     */
    fun computeTabProximity(
        tabIndex: Int,
        continuousPosition: Float,
    ): Float {
        return (1f - abs(continuousPosition - tabIndex.toFloat())).coerceIn(0f, 1f)
    }
}
