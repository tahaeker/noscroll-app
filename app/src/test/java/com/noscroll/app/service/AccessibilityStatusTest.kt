package com.noscroll.app.service

import com.noscroll.app.ui.DeviceOemHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityStatusTest {

    @Test
    fun resolveBindingState_distinguishesActiveUnboundAndDisabled() {
        assertEquals(
            AccessibilityBindingState.ACTIVE_BOUND,
            AccessibilityStatusChecker.resolveBindingState(
                isLiveServiceBound = true,
                isListedInActiveManager = false,
                isAccessibilitySettingEnabled = false,
                isListedInSecureSettings = false,
            ),
        )

        assertEquals(
            AccessibilityBindingState.ACTIVE_BOUND,
            AccessibilityStatusChecker.resolveBindingState(
                isLiveServiceBound = false,
                isListedInActiveManager = true,
                isAccessibilitySettingEnabled = true,
                isListedInSecureSettings = true,
            ),
        )

        // Android 14+ senaryosu: ayarlarda açık ama sistem bağı kopmuş (Crashed services)
        assertEquals(
            AccessibilityBindingState.ENABLED_BUT_UNBOUND,
            AccessibilityStatusChecker.resolveBindingState(
                isLiveServiceBound = false,
                isListedInActiveManager = false,
                isAccessibilitySettingEnabled = false,
                isListedInSecureSettings = true,
            ),
        )

        assertEquals(
            AccessibilityBindingState.NOT_ENABLED,
            AccessibilityStatusChecker.resolveBindingState(
                isLiveServiceBound = false,
                isListedInActiveManager = false,
                isAccessibilitySettingEnabled = false,
                isListedInSecureSettings = false,
            ),
        )
    }

    @Test
    fun oemAccessibilityGuides_matchManufacturerMenus() {
        val xiaomi = DeviceOemHelper.getProfile("Xiaomi", "POCO")
        assertTrue(xiaomi.accessibilityMenuPath.contains("İndirilen Uygulamalar"))
        assertTrue(xiaomi.accessibilitySteps.any { it.contains("İndirilen Uygulamalar") })

        val samsung = DeviceOemHelper.getProfile("samsung", "samsung")
        assertTrue(samsung.accessibilityMenuPath.contains("Yüklü Uygulamalar"))
        assertTrue(samsung.accessibilitySteps.any { it.contains("Yüklü Uygulamalar") })
        assertTrue(samsung.secondaryGuideHint.contains("Asla uyutmayan"))

        val samsungEn = DeviceOemHelper.getProfile("samsung", "samsung", isEnglish = true)
        assertTrue(samsungEn.accessibilityMenuPath.contains("Installed Apps"))
        assertTrue(samsungEn.secondaryGuideHint.contains("Never Sleeping Apps"))

        val xiaomiEn = DeviceOemHelper.getProfile("Xiaomi", "Redmi", isEnglish = true)
        assertTrue(xiaomiEn.accessibilityMenuPath.contains("Downloaded Apps"))
    }
}
