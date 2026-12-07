package com.noscroll.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.noscroll.app.data.AppLanguage
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.ThemeMode
import com.noscroll.app.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gerçek cihaz üzerinde 4 sekmeli HorizontalPager + Liquid Glass UI Kabul (Acceptance) Testleri.
 */
@RunWith(AndroidJUnit4::class)
class NoScrollAcceptanceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForRootReady() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            try {
                composeRule.onAllNodesWithTag("tab_more").fetchSemanticsNodes().isNotEmpty()
            } catch (_: IllegalStateException) {
                false
            }
        }
    }

    @Test
    fun overviewPage_showsFourLiquidGlassTabsAndBentoMetrics() {
        waitForRootReady()
        composeRule.onNodeWithTag("brand_title").assertIsDisplayed()
        composeRule.onNodeWithTag("focus_orb_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("status_headline").assertIsDisplayed()
        composeRule.onNodeWithTag("primary_cta_button").assertIsDisplayed()
        composeRule.onNodeWithTag("bento_saved_time").assertIsDisplayed()
        composeRule.onNodeWithTag("bento_export_gmail_link").assertIsDisplayed()
        composeRule.onNodeWithTag("bento_today_count").assertIsDisplayed()
        composeRule.onNodeWithTag("bento_total_count").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_overview").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_platforms").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_device").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_more").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_subtab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_subtab_1").assertIsDisplayed()
    }

    @Test
    fun overviewPage_switchesBetweenShieldAndScreenTimeSubTabs() {
        waitForRootReady()

        // Alt sekme 1: Ekran Süresi (izin varsa özet kartı, yoksa sakin izin kartı görünür)
        composeRule.onNodeWithTag("overview_subtab_1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            val hasPermCard = composeRule.onAllNodesWithTag("usage_permission_card").fetchSemanticsNodes().isNotEmpty()
            val hasSummaryCard = composeRule.onAllNodesWithTag("usage_summary_card").fetchSemanticsNodes().isNotEmpty()
            hasPermCard || hasSummaryCard
        }

        // Alt sekme 0: Yalın Koruma görünümüne geri dön
        composeRule.onNodeWithTag("overview_subtab_0").performClick()
        waitForTag("focus_orb_hero")
        composeRule.onNodeWithTag("focus_orb_hero").assertIsDisplayed()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            try {
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            } catch (_: IllegalStateException) {
                false
            }
        }
    }

    @Test
    fun horizontalPager_swipesBetweenAllFourPagesWithTouchGesture() {
        waitForRootReady()

        // 0 (Koruma) -> 1 (Platform)
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput {
            swipeLeft(startX = width * 0.82f, endX = width * 0.18f)
        }
        waitForTag("switch_youtube")
        composeRule.onNodeWithTag("switch_youtube").assertIsDisplayed()

        // 1 (Platform) -> 2 (Cihaz)
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput {
            swipeLeft(startX = width * 0.82f, endX = width * 0.18f)
        }
        waitForTag("setup_stepper_card")
        composeRule.onNodeWithTag("setup_stepper_card").assertIsDisplayed()

        // 2 (Cihaz) -> 3 (Diğer)
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput {
            swipeLeft(startX = width * 0.82f, endX = width * 0.18f)
        }
        waitForTag("app_preferences_card")
        composeRule.onNodeWithTag("app_preferences_card").assertIsDisplayed()

        // 3 (Diğer) -> 2 (Cihaz) geri kaydır (Android kenar geri-hareket bölgesinden uzak)
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput {
            swipeRight(startX = width * 0.22f, endX = width * 0.85f)
        }
        waitForTag("oem_card")
        composeRule.onNodeWithTag("oem_card").assertIsDisplayed()
    }

    @Test
    fun platformsPage_allowsTogglingYouTubeAndSyncsSettings() {
        waitForRootReady()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = AppSettings.getInstance(context)
        val initial = settings.isYouTubeEnabled

        try {
            composeRule.onNodeWithTag("tab_platforms").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("switch_youtube").assertIsDisplayed()
            composeRule.onNodeWithTag("switch_youtube").performClick()
            composeRule.waitForIdle()
            assertEquals(!initial, settings.isYouTubeEnabled)

            composeRule.onNodeWithTag("switch_youtube").performClick()
            composeRule.waitForIdle()
            assertEquals(initial, settings.isYouTubeEnabled)
        } finally {
            settings.isYouTubeEnabled = initial
        }
    }

    @Test
    fun devicePage_fitsSingleScreenAndOpensOemGuideSheet() {
        waitForRootReady()
        composeRule.onNodeWithTag("tab_device").performClick()
        composeRule.waitForIdle()

        // Sıfır kaydırma doğrulaması: Stepper, OEM kartı ve Gizlilik kartı aynı anda görünür
        composeRule.onNodeWithTag("setup_stepper_card").assertIsDisplayed()
        composeRule.onNodeWithTag("oem_card").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_verification_card").assertIsDisplayed()

        composeRule.onNodeWithTag("step_accessibility").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accessibility_guide_sheet").assertIsDisplayed()
    }

    @Test
    fun morePage_switchesLanguageThemeResetDialogAndFeedbackSubTab() {
        waitForRootReady()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = AppSettings.getInstance(context)
        val initialLang = settings.appLanguage
        val initialTheme = settings.themeMode

        try {
            composeRule.onNodeWithTag("tab_more").performClick()
            composeRule.waitForIdle()

            // Alt bölüm 0: Uygulama Ayarları (Dil, Tema, Onaylı Sıfırlama)
            composeRule.onNodeWithTag("app_preferences_card").assertIsDisplayed()

            composeRule.onNodeWithTag("lang_opt_1").performClick()
            composeRule.waitForIdle()
            assertEquals(AppLanguage.EN, settings.appLanguage)

            composeRule.onNodeWithTag("lang_opt_0").performClick()
            composeRule.waitForIdle()
            assertEquals(AppLanguage.TR, settings.appLanguage)

            composeRule.onNodeWithTag("theme_opt_1").performClick()
            composeRule.waitForIdle()
            assertEquals(ThemeMode.DARK, settings.themeMode)

            composeRule.onNodeWithTag("theme_opt_0").performClick()
            composeRule.waitForIdle()
            assertEquals(ThemeMode.SYSTEM, settings.themeMode)

            // Onay diyaloğunu aç ve vazgeç (gerçek kullanıcı sayaçlarını silme!)
            composeRule.onNodeWithTag("btn_reset_metrics").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("reset_confirm_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("cancel_reset_btn").performClick()
            composeRule.waitForIdle()

            // Alt bölüm 1: Görüş (İstek & Görüşler + İstatistik Aktarımı)
            composeRule.onNodeWithTag("more_subtab_1").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("feedback_card").assertIsDisplayed()
            composeRule.onNodeWithTag("feedback_cat_bug").performClick()
            composeRule.onNodeWithTag("feedback_title_input").performTextInput("Test")
            composeRule.onNodeWithTag("btn_send_feedback_gmail").assertIsDisplayed()
            composeRule.onNodeWithTag("btn_export_stats_gmail").assertIsDisplayed()
        } finally {
            settings.appLanguage = initialLang
            settings.themeMode = initialTheme
        }
    }
}
