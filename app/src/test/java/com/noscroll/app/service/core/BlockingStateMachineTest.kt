package com.noscroll.app.service.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingStateMachineTest {

    @Test
    fun rapidFourClickScenario_retriesQuicklyAndDeduplicatesMetric() {
        val fsm = BlockingStateMachine(
            scrollDebounceMs = 300L,
            exitRetryWindowMs = 350L,
            sessionDedupWindowMs = 15_000L,
        )

        val pkg = "com.google.android.youtube"

        // 1. İlk Shorts tespiti ve tahliye (t = 1000ms)
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION, 1000L))
        val first = fsm.onEvaluationResult(pkg, "youtube", shortDetected = true, actionExecuted = true, nowMs = 1000L)
        assertTrue("İlk oturum metriği artırmalı", first.shouldIncrementMetric)
        assertEquals(BlockingStateMachine.ScreenState.EXITING, first.newState)

        // 2. 200ms sonra (350ms penceresi içinde) tekrar tetikleme yapılmaz
        assertFalse(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.CONTENT_UPDATE, 1200L))

        // 3. 360ms sonra (eski 1000ms körlüğüne takılmadan!) yeniden kontrol açılır
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.CONTENT_UPDATE, 1360L))
        val retry = fsm.onEvaluationResult(pkg, "youtube", shortDetected = true, actionExecuted = true, nowMs = 1360L)
        assertFalse("15 sn penceresindeki tekrar tahliye metriği şişirmemeli", retry.shouldIncrementMetric)

        // 4. 16 saniye sonra yeni bir Shorts girişi yeni oturum sayılır
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION, 17_000L))
        val nextSession = fsm.onEvaluationResult(pkg, "youtube", shortDetected = true, actionExecuted = true, nowMs = 17_000L)
        assertTrue("15 sn sonrası yeni giriş +1 oturum sayılmalı", nextSession.shouldIncrementMetric)
    }

    @Test
    fun normalFeedScrolling_isDebouncedButNavigationIsImmediate() {
        val fsm = BlockingStateMachine(scrollDebounceMs = 300L)
        val pkg = "com.instagram.android"

        // Normal gönderi ekranına girildi
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION, 1000L))
        fsm.onEvaluationResult(pkg, "instagram", shortDetected = false, actionExecuted = false, nowMs = 1000L)
        assertEquals(BlockingStateMachine.ScreenState.NORMAL_CONTENT, fsm.currentState)

        // 100ms sonra gelen scroll olayı debounce edilir (akıcı kaydırma!)
        assertFalse(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.SCROLL, 1100L))

        // Ancak sekme/ekran tıklaması (PRIORITY_NAVIGATION) anında değerlendirilir
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION, 1120L))

        // 300ms dolunca scroll yeniden kontrol edilir
        assertTrue(fsm.shouldEvaluate(pkg, BlockingStateMachine.EventPriority.SCROLL, 1350L))
    }

    @Test
    fun switchingApps_resetsStateImmediately() {
        val fsm = BlockingStateMachine(scrollDebounceMs = 300L)
        fsm.shouldEvaluate("com.instagram.android", BlockingStateMachine.EventPriority.PRIORITY_NAVIGATION, 1000L)
        fsm.onEvaluationResult("com.instagram.android", "instagram", shortDetected = false, actionExecuted = false, nowMs = 1000L)

        // 10ms sonra YouTube'a geçildiğinde beklemeden çalışmalı
        assertTrue(fsm.shouldEvaluate("com.google.android.youtube", BlockingStateMachine.EventPriority.SCROLL, 1010L))
        assertEquals(BlockingStateMachine.ScreenState.IDLE, fsm.currentState)
    }
}
