package com.noscroll.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.noscroll.app.service.ShortsBlockerService

/**
 * Manufacturer-aware background reliability and accessibility setup helper.
 * Provides tailored setup guidance and settings intents for Xiaomi/HyperOS, Samsung One UI,
 * Oppo/Realme/OnePlus, Huawei/Honor, and stock Android devices in both Turkish and English.
 */
object DeviceOemHelper {

    private const val TAG = "DeviceOemHelper"
    private const val ACTION_ACCESSIBILITY_DETAILS = "android.settings.ACCESSIBILITY_DETAILS_SETTINGS"
    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args"

    enum class OemFamily {
        XIAOMI,
        SAMSUNG,
        OPPO_REALME_ONEPLUS,
        HUAWEI_HONOR,
        GENERIC_ANDROID,
    }

    data class OemProfile(
        val family: OemFamily,
        val cardTitle: String,
        val stepBatterySubtitle: String,
        val inactiveDescription: String,
        val secondaryButtonLabel: String,
        val secondaryGuideHint: String,
        val accessibilityMenuPath: String,
        val accessibilitySteps: List<String>,
    )

    fun detectOemFamily(
        manufacturer: String = Build.MANUFACTURER ?: "",
        brand: String = Build.BRAND ?: "",
    ): OemFamily {
        val combined = "$manufacturer $brand".lowercase()
        return when {
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") ->
                OemFamily.XIAOMI
            combined.contains("samsung") ->
                OemFamily.SAMSUNG
            combined.contains("oppo") || combined.contains("realme") || combined.contains("oneplus") ->
                OemFamily.OPPO_REALME_ONEPLUS
            combined.contains("huawei") || combined.contains("honor") ->
                OemFamily.HUAWEI_HONOR
            else -> OemFamily.GENERIC_ANDROID
        }
    }

    fun getProfile(
        manufacturer: String = Build.MANUFACTURER ?: "",
        brand: String = Build.BRAND ?: "",
        isEnglish: Boolean = false,
    ): OemProfile {
        return if (isEnglish) {
            englishProfile(detectOemFamily(manufacturer, brand))
        } else {
            turkishProfile(detectOemFamily(manufacturer, brand))
        }
    }

    private fun turkishProfile(family: OemFamily): OemProfile = when (family) {
        OemFamily.XIAOMI -> OemProfile(
            family = OemFamily.XIAOMI,
            cardTitle = "Xiaomi / HyperOS Arka Plan Dayanıklılığı",
            stepBatterySubtitle = "Pil kısıtlamasını kaldırıp Otomatik Başlatma iznini açın.",
            inactiveDescription = "MIUI / HyperOS üzerinde servisin kapatılmaması için Pil Tasarrufu'nu 'Kısıtlama Yok' yapın, Otomatik Başlatma'yı açın ve uygulamayı son uygulamalarda kilitleyin.",
            secondaryButtonLabel = "Otomatik Başlatma İzni Aç",
            secondaryGuideHint = "Açılan ekranda NoScroll için 'Otomatik Başlatma' iznini aktif edin.",
            accessibilityMenuPath = "İndirilen Uygulamalar → NoScroll",
            accessibilitySteps = listOf(
                "Erişilebilirlik ekranının en altındaki 'İndirilen Uygulamalar' sekmesine dokun.",
                "Listeden 'NoScroll' servisini seç.",
                "'NoScroll kullan' anahtarını aç (zaten açıksa kapatıp tekrar aç).",
            ),
        )
        OemFamily.SAMSUNG -> OemProfile(
            family = OemFamily.SAMSUNG,
            cardTitle = "Samsung One UI Arka Plan Dayanıklılığı",
            stepBatterySubtitle = "Pil: Kısıtlanmamış ve Asla Uyutmayan Uygulamalar'a ekleyin.",
            inactiveDescription = "One UI Cihaz Bakımı servisi kapatmasın diye Uygulama Bilgisi → Pil → 'Kısıtlanmamış' seçin ve Cihaz Bakımı → Arka Plan Kullanım Sınırları → 'Asla uyutmayan uygulamalar' listesine NoScroll'u ekleyin.",
            secondaryButtonLabel = "Samsung Pil / Uygulama Ayarı",
            secondaryGuideHint = "Pil → Kısıtlanmamış seçin ve Cihaz Bakımı'nda 'Asla uyutmayan uygulamalar'a ekleyin.",
            accessibilityMenuPath = "Yüklü Uygulamalar → NoScroll",
            accessibilitySteps = listOf(
                "Erişilebilirlik ekranında 'Yüklü Uygulamalar' bölümüne dokun.",
                "Listeden 'NoScroll' uygulamasını seç.",
                "Anahtarı açıp sistem onayını kabul et (zaten açıksa kapatıp tekrar aç).",
            ),
        )
        OemFamily.OPPO_REALME_ONEPLUS -> OemProfile(
            family = OemFamily.OPPO_REALME_ONEPLUS,
            cardTitle = "ColorOS / OxygenOS Arka Plan Dayanıklılığı",
            stepBatterySubtitle = "Arka plan etkinliğine ve otomatik başlatmaya izin verin.",
            inactiveDescription = "Servisin arka planda kapanmaması için Pil Kullanımı altında 'Arka plan etkinliğine izin ver' ve 'Otomatik başlatma' seçeneklerini açın.",
            secondaryButtonLabel = "Arka Plan Başlatma Ayarı",
            secondaryGuideHint = "NoScroll için otomatik başlatma ve arka plan iznini etkinleştirin.",
            accessibilityMenuPath = "İndirilen Uygulamalar → NoScroll",
            accessibilitySteps = listOf(
                "Erişilebilirlik altında 'İndirilen Uygulamalar' sekmesine gir.",
                "'NoScroll' servisini seç ve etkinleştir (zaten açıksa kapatıp tekrar aç).",
            ),
        )
        OemFamily.HUAWEI_HONOR -> OemProfile(
            family = OemFamily.HUAWEI_HONOR,
            cardTitle = "EMUI / MagicOS Arka Plan Dayanıklılığı",
            stepBatterySubtitle = "Uygulama Başlatma ayarını Manuel olarak yapılandırın.",
            inactiveDescription = "Servisin kesintisiz çalışması için Uygulama Başlatma ekranında NoScroll'u 'Manuel yönet' yapıp arka planda çalışmaya izin verin.",
            secondaryButtonLabel = "Uygulama Başlatma Yönetimi",
            secondaryGuideHint = "NoScroll için 'Otomatik yönet'i kapatıp tüm başlatma izinlerini açın.",
            accessibilityMenuPath = "Yüklü Servisler → NoScroll",
            accessibilitySteps = listOf(
                "Erişilebilirlik ekranında 'Yüklü Servisler' bölümünü aç.",
                "'NoScroll'u seçip servisi aktif et (zaten açıksa kapatıp tekrar aç).",
            ),
        )
        OemFamily.GENERIC_ANDROID -> OemProfile(
            family = OemFamily.GENERIC_ANDROID,
            cardTitle = "Arka Plan & Pil Dayanıklılığı",
            stepBatterySubtitle = "Pil optimizasyonunu kapatıp arka plan iznini koruyun.",
            inactiveDescription = "Android Doze modunun servisi duraklatmaması için Pil ayarını 'Kısıtlanmamış' yapın ve 'Kullanılmıyorsa uygulama etkinliğini duraklat' seçeneğini kapatın.",
            secondaryButtonLabel = "Uygulama Bilgisi & İzinler",
            secondaryGuideHint = "Pil → Kısıtlanmamış seçin ve kullanılmayan uygulama izni duraklatmayı kapatın.",
            accessibilityMenuPath = "İndirilen Uygulamalar → NoScroll",
            accessibilitySteps = listOf(
                "Erişilebilirlik ekranında 'İndirilen Uygulamalar' bölümüne in.",
                "'NoScroll'u seç ve 'NoScroll kullan' anahtarını aç (zaten açıksa kapatıp tekrar aç).",
            ),
        )
    }

    private fun englishProfile(family: OemFamily): OemProfile = when (family) {
        OemFamily.XIAOMI -> OemProfile(
            family = OemFamily.XIAOMI,
            cardTitle = "Xiaomi / HyperOS Background Reliability",
            stepBatterySubtitle = "Disable battery restrictions and enable Autostart.",
            inactiveDescription = "To prevent MIUI / HyperOS from stopping the service, set Battery Saver to 'No restrictions', enable Autostart, and lock NoScroll in Recents.",
            secondaryButtonLabel = "Autostart Settings",
            secondaryGuideHint = "Enable 'Autostart' for NoScroll on the next screen.",
            accessibilityMenuPath = "Downloaded Apps → NoScroll",
            accessibilitySteps = listOf(
                "Open 'Downloaded Apps' at the bottom of Accessibility settings.",
                "Select 'NoScroll' from the list.",
                "Turn on 'Use NoScroll' (if already on, toggle off and back on).",
            ),
        )
        OemFamily.SAMSUNG -> OemProfile(
            family = OemFamily.SAMSUNG,
            cardTitle = "Samsung One UI Background Reliability",
            stepBatterySubtitle = "Set Battery to Unrestricted and add to Never Sleeping Apps.",
            inactiveDescription = "Open App Info → Battery → 'Unrestricted', and add NoScroll to Device Care → Battery → Background usage limits → 'Never auto sleeping apps'.",
            secondaryButtonLabel = "App Battery Info",
            secondaryGuideHint = "Set Battery to 'Unrestricted' and add NoScroll to Never Sleeping Apps.",
            accessibilityMenuPath = "Installed Apps → NoScroll",
            accessibilitySteps = listOf(
                "Tap 'Installed Apps' inside Accessibility settings.",
                "Select 'NoScroll' from the list.",
                "Enable the switch and confirm (if already on, toggle off and back on).",
            ),
        )
        OemFamily.OPPO_REALME_ONEPLUS -> OemProfile(
            family = OemFamily.OPPO_REALME_ONEPLUS,
            cardTitle = "ColorOS / OxygenOS Background Reliability",
            stepBatterySubtitle = "Allow background activity and auto-launch.",
            inactiveDescription = "Under Battery Usage, enable 'Allow background activity' and 'Allow auto-launch' so the protection service remains active.",
            secondaryButtonLabel = "Auto-Launch",
            secondaryGuideHint = "Enable auto-launch and background activity for NoScroll.",
            accessibilityMenuPath = "Downloaded Apps → NoScroll",
            accessibilitySteps = listOf(
                "Open 'Downloaded Apps' under Accessibility.",
                "Select 'NoScroll' and enable it (if already on, toggle off and back on).",
            ),
        )
        OemFamily.HUAWEI_HONOR -> OemProfile(
            family = OemFamily.HUAWEI_HONOR,
            cardTitle = "EMUI / MagicOS Background Reliability",
            stepBatterySubtitle = "Set App Launch to Manage Manually.",
            inactiveDescription = "Open App Launch settings, switch NoScroll to 'Manage manually', and enable auto-launch and run-in-background.",
            secondaryButtonLabel = "App Launch",
            secondaryGuideHint = "Disable 'Manage automatically' for NoScroll and allow background run.",
            accessibilityMenuPath = "Installed Services → NoScroll",
            accessibilitySteps = listOf(
                "Open 'Installed Services' inside Accessibility.",
                "Select 'NoScroll' and turn it on (if already on, toggle off and back on).",
            ),
        )
        OemFamily.GENERIC_ANDROID -> OemProfile(
            family = OemFamily.GENERIC_ANDROID,
            cardTitle = "Background & Battery Reliability",
            stepBatterySubtitle = "Disable battery optimization to keep protection active.",
            inactiveDescription = "Set Battery usage to 'Unrestricted' and disable 'Pause app activity if unused' in App Info so Android Doze does not suspend protection.",
            secondaryButtonLabel = "App Info",
            secondaryGuideHint = "Set Battery to 'Unrestricted' and disable unused app hibernation.",
            accessibilityMenuPath = "Downloaded Apps → NoScroll",
            accessibilitySteps = listOf(
                "Scroll to 'Downloaded Apps' in Accessibility settings.",
                "Select 'NoScroll' and enable 'Use NoScroll' (if already on, toggle off and back on).",
            ),
        )
    }

    fun getRestrictedSettingsGuideIfNeeded(isEnglish: Boolean = false): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return if (isEnglish) {
            "Android 13+ note: If Accessibility is greyed out for sideloaded APKs, open App Info → top-right ⋮ → 'Allow restricted settings'."
        } else {
            "Android 13+ notu: Erişilebilirlik kilitli görünüyorsa Uygulama Bilgisi → sağ üst ⋮ → 'Kısıtlı ayarlara izin ver' adımıyla kilidi açın."
        }
    }

    fun getUsageRestrictedSettingsGuideIfNeeded(isEnglish: Boolean = false): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return if (isEnglish) {
            "Android 13+ note: If Usage Access is greyed out for sideloaded APKs, open App Info → top-right ⋮ → 'Allow restricted settings'."
        } else {
            "Android 13+ notu: Kullanım Erişimi kilitli görünüyorsa Uygulama Bilgisi → sağ üst ⋮ → 'Kısıtlı ayarlara izin ver' adımıyla kilidi açın."
        }
    }

    /**
     * Kullanım Erişimi (Usage Access) ayarını 3 aşamalı güvenli fallback ile açar:
     * 1. Android 10+: Doğrudan package:<pkg> hedefli ACTION_USAGE_ACCESS_SETTINGS
     * 2. Genel ACTION_USAGE_ACCESS_SETTINGS listesi
     * 3. Uygulama Bilgisi ekranı
     */
    fun openUsageAccessSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val directIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(directIntent)
                return true
            } catch (e: Exception) {
                Log.d(TAG, "Direct usage access intent unavailable, falling back: ${e.message}")
            }
        }

        return try {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open usage access settings", e)
            openAppDetailsSettings(context)
        }
    }

    /**
     * Opens the closest available Accessibility screen for NoScroll using a 3-stage fallback:
     * 1. Direct ACCESSIBILITY_DETAILS_SETTINGS targeting ShortsBlockerService
     * 2. ACTION_ACCESSIBILITY_SETTINGS with fragment highlight extras
     * 3. Standard ACTION_ACCESSIBILITY_SETTINGS
     */
    fun openAccessibilityForNoScroll(context: Context): Boolean {
        val componentFlat = ComponentName(context, ShortsBlockerService::class.java).flattenToString()

        try {
            val detailsIntent = Intent(ACTION_ACCESSIBILITY_DETAILS).apply {
                putExtra(Intent.EXTRA_COMPONENT_NAME, componentFlat)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(detailsIntent)
            return true
        } catch (e: Exception) {
            Log.d(TAG, "ACCESSIBILITY_DETAILS_SETTINGS unavailable, trying highlight intent: ${e.message}")
        }

        try {
            val argsBundle = Bundle().apply {
                putString(EXTRA_FRAGMENT_ARG_KEY, componentFlat)
            }
            val highlightIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                putExtra(EXTRA_FRAGMENT_ARG_KEY, componentFlat)
                putExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS, argsBundle)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(highlightIntent)
            return true
        } catch (e: Exception) {
            Log.d(TAG, "Highlight accessibility intent unavailable: ${e.message}")
        }

        return try {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open accessibility settings", e)
            openAppDetailsSettings(context)
        }
    }

    fun openOemBackgroundSettings(context: Context): Boolean {
        val packageName = context.packageName
        val candidateIntents = when (detectOemFamily()) {
            OemFamily.XIAOMI -> listOf(
                Intent().setComponent(
                    ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                ),
                Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
                Intent().apply {
                    component = ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                    putExtra("package_name", packageName)
                },
                Intent().apply {
                    component = ComponentName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    putExtra("extra_pkgname", packageName)
                },
            )
            OemFamily.SAMSUNG -> listOf(
                Intent().setComponent(
                    ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                ),
                Intent().setComponent(
                    ComponentName("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                ),
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                },
            )
            OemFamily.OPPO_REALME_ONEPLUS -> listOf(
                Intent().setComponent(
                    ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                ),
                Intent().setComponent(
                    ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"),
                ),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            )
            OemFamily.HUAWEI_HONOR -> listOf(
                Intent().setComponent(
                    ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                ),
                Intent().setComponent(
                    ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
                ),
            )
            OemFamily.GENERIC_ANDROID -> emptyList()
        }

        for (intent in candidateIntents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                Log.d(TAG, "OEM intent unavailable: ${intent.component?.className}")
            }
        }

        return openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open app details settings", e)
            false
        }
    }
}
