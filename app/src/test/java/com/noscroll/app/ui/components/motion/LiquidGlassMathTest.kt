package com.noscroll.app.ui.components.motion

import com.noscroll.app.data.MetricsFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassMathTest {

    @Test
    fun continuousPosition_clampsWithinValidPageBounds() {
        assertEquals(0f, LiquidGlassMath.computeContinuousPosition(0, -0.3f, 4), 0.001f)
        assertEquals(1.5f, LiquidGlassMath.computeContinuousPosition(1, 0.5f, 4), 0.001f)
        assertEquals(3f, LiquidGlassMath.computeContinuousPosition(3, 0.4f, 4), 0.001f)
    }

    @Test
    fun liquidStretch_peaksAtMidSwipeAndSettlesAtRest() {
        assertEquals(1f, LiquidGlassMath.computeLiquidStretchX(0f), 0.001f)
        assertEquals(1f, LiquidGlassMath.computeLiquidStretchY(0f), 0.001f)

        val midX = LiquidGlassMath.computeLiquidStretchX(0.5f)
        val midY = LiquidGlassMath.computeLiquidStretchY(0.5f)
        assertEquals(1.16f, midX, 0.002f)
        assertEquals(0.945f, midY, 0.002f)

        // Reduced motion modunda esneme devre dışı kalmalı
        assertEquals(1f, LiquidGlassMath.computeLiquidStretchX(0.5f, reducedMotion = true), 0.001f)
        assertEquals(1f, LiquidGlassMath.computeLiquidStretchY(0.5f, reducedMotion = true), 0.001f)
    }

    @Test
    fun tabProximity_interpolatesSmoothlyAcrossAdjacentTabs() {
        assertEquals(1f, LiquidGlassMath.computeTabProximity(1, 1.0f), 0.001f)
        assertEquals(0.5f, LiquidGlassMath.computeTabProximity(1, 1.5f), 0.001f)
        assertEquals(0.5f, LiquidGlassMath.computeTabProximity(2, 1.5f), 0.001f)
        assertEquals(0f, LiquidGlassMath.computeTabProximity(0, 1.5f), 0.001f)
    }

    @Test
    fun englishMetricsFormatter_formatsCleanly() {
        assertEquals("0m", MetricsFormatter.formatSavedTime(0, isEnglish = true))
        assertEquals("~30s", MetricsFormatter.formatSavedTime(1, isEnglish = true))
        assertEquals("~8h 38m", MetricsFormatter.formatSavedTime(1036, isEnglish = true))
        assertTrue(MetricsFormatter.formatWidgetSavedTime(2, isEnglish = true).endsWith("saved"))
    }
}
