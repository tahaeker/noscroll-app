package com.noscroll.app.ui.viewmodel

import com.noscroll.app.service.AccessibilityBindingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Zorunlu (erişilebilirlik) ve opsiyonel (bildirim + pil) izinlerin ayrıştırılmasını ve
 * kurulum uyarısı modunu doğrulayan saf birim testleri.
 *
 * Kök neden regresyon koruması: Erişilebilirlik aktifken, yalnızca pil/bildirim eksikliği
 * ana ekranda "zorunlu kurulum" uyarısını ASLA tetiklememelidir.
 */
class SetupPromptTest {

    private fun state(
        a11y: AccessibilityBindingState,
        notification: Boolean = true,
        battery: Boolean = true,
        completedOnce: Boolean = false,
    ) = SystemStatusState(
        accessibilityState = a11y,
        isNotificationGranted = notification,
        isBatteryIgnored = battery,
        hasCompletedSetupOnce = completedOnce,
    )

    @Test
    fun protectionReady_requiresOnlyAccessibility() {
        val s = state(AccessibilityBindingState.ACTIVE_BOUND, notification = false, battery = false)
        assertTrue(s.isProtectionReady)
    }

    @Test
    fun requiredAttention_ignoresOptionalHardening() {
        val ready = state(AccessibilityBindingState.ACTIVE_BOUND, notification = false, battery = false)
        assertFalse(ready.needsRequiredAttention)

        val off = state(AccessibilityBindingState.NOT_ENABLED)
        assertTrue(off.needsRequiredAttention)

        val unbound = state(AccessibilityBindingState.ENABLED_BUT_UNBOUND)
        assertTrue(unbound.needsRequiredAttention)
    }

    @Test
    fun setupPromptMode_firstTimeVersusReconnect() {
        assertEquals(
            SetupPromptMode.NONE,
            state(AccessibilityBindingState.ACTIVE_BOUND).setupPromptMode,
        )
        assertEquals(
            SetupPromptMode.RECONNECT,
            state(AccessibilityBindingState.ENABLED_BUT_UNBOUND).setupPromptMode,
        )
        assertEquals(
            SetupPromptMode.FIRST_TIME_SETUP,
            state(AccessibilityBindingState.NOT_ENABLED, completedOnce = false).setupPromptMode,
        )
        assertEquals(
            SetupPromptMode.RECONNECT,
            state(AccessibilityBindingState.NOT_ENABLED, completedOnce = true).setupPromptMode,
        )
    }

    @Test
    fun optionalHardeningRemaining_countsNotificationAndBattery() {
        assertEquals(
            0,
            state(AccessibilityBindingState.ACTIVE_BOUND, notification = true, battery = true).optionalHardeningRemaining,
        )
        assertEquals(
            1,
            state(AccessibilityBindingState.ACTIVE_BOUND, notification = true, battery = false).optionalHardeningRemaining,
        )
        assertEquals(
            2,
            state(AccessibilityBindingState.ACTIVE_BOUND, notification = false, battery = false).optionalHardeningRemaining,
        )
    }
}
