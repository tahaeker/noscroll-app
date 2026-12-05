package com.noscroll.app

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.noscroll.app.data.AppSettings
import com.noscroll.app.service.ShortsBlockerService
import com.noscroll.app.service.core.rules.RuleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gerçek Android çalışma zamanında (cihaz/emülatör) çalışan Entegrasyon Testleri:
 * - Manifest güvenlik garantileri (sıfır INTERNET, sıfır SYSTEM_ALERT_WINDOW, tek süreç)
 * - Gerçek AssetManager üzerinden rules_config.json yüklemesi
 * - AppSettings StateFlow + SharedPreferences kalıcılığı ve mola akışı
 */
@RunWith(AndroidJUnit4::class)
class AppIntegrationTest {

    @Suppress("DEPRECATION")
    @Test
    fun manifestSecurityAndSingleProcessInvariants_holdAtRuntime() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES,
        )

        val permissions = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        assertFalse(
            "INTERNET izni kesinlikle bulunmamalı",
            permissions.contains(android.Manifest.permission.INTERNET),
        )
        assertFalse(
            "Kullanılmayan SYSTEM_ALERT_WINDOW izni bulunmamalı",
            permissions.contains(android.Manifest.permission.SYSTEM_ALERT_WINDOW),
        )

        val blockerService = pkgInfo.services?.firstOrNull {
            it.name == ShortsBlockerService::class.java.name
        }
        assertNotNull("ShortsBlockerService manifestte tanımlı olmalı", blockerService)
        assertEquals(
            "ShortsBlockerService ana süreç ile aynı süreçte (Single-Process) çalışmalı",
            context.packageName,
            blockerService?.processName,
        )
    }

    @Test
    fun ruleEngine_loadsPackagedRulesConfigAsset() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        RuleEngine.init(context)

        assertTrue(RuleEngine.getYouTubeRules().reelContainerPatterns.size >= 20)
        assertTrue(RuleEngine.getInstagramRules().storyTextVetoIdentifiers.contains("mesaj gönder"))
        assertTrue(RuleEngine.getBrowserRules().browserPackages.contains("com.android.chrome"))
        assertTrue(RuleEngine.getBrowserRules().browserPackages.contains("com.microsoft.emmx"))
        assertTrue(RuleEngine.getTikTokRules().packageNames.contains("com.zhiliaoapp.musically"))
    }

    @Test
    fun appSettings_pauseAndPlatformToggle_updateStateFlowImmediately() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = AppSettings.getInstance(context)

        val originalYt = settings.isYouTubeEnabled
        val originalPausedUntil = settings.pausedUntilTimestamp
        try {
            settings.isYouTubeEnabled = false
            assertFalse(settings.config.value.youtubeEnabled)

            settings.isYouTubeEnabled = true
            assertTrue(settings.config.value.youtubeEnabled)

            settings.pauseForDuration(60_000L)
            assertTrue(settings.isPaused)

            settings.resumeProtection()
            assertFalse(settings.isPaused)
        } finally {
            settings.isYouTubeEnabled = originalYt
            settings.pausedUntilTimestamp = originalPausedUntil
        }
    }
}
