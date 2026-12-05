package com.noscroll.app.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager

/**
 * Erişilebilirlik servisinin işletim sistemindeki gerçek bağlanma durumunu 3 net halde ayırt eder.
 */
enum class AccessibilityBindingState {
    /** Servis işletim sistemi tarafından aktif olarak bağlanmış ve olayları dinliyor. */
    ACTIVE_BOUND,

    /** Ayarlarda açık görünüyor ancak güncelleme veya OEM temizliği sonrası sistem bağı kopmuş (Crashed/Unbound). */
    ENABLED_BUT_UNBOUND,

    /** Ayarlarda henüz etkinleştirilmemiş. */
    NOT_ENABLED,
}

object AccessibilityStatusChecker {

    fun check(context: Context): AccessibilityBindingState {
        val isLiveBound = ShortsBlockerService.isServiceBound.value
        val isListedActive = isListedInAccessibilityManager(context)
        val isGlobalEnabled = isAccessibilityGloballyEnabled(context)
        val isInSecureSettings = isListedInSecureSettings(context)

        return resolveBindingState(
            isLiveServiceBound = isLiveBound,
            isListedInActiveManager = isListedActive,
            isAccessibilitySettingEnabled = isGlobalEnabled,
            isListedInSecureSettings = isInSecureSettings,
        )
    }

    internal fun resolveBindingState(
        isLiveServiceBound: Boolean,
        isListedInActiveManager: Boolean,
        isAccessibilitySettingEnabled: Boolean,
        isListedInSecureSettings: Boolean,
    ): AccessibilityBindingState {
        return when {
            isLiveServiceBound -> AccessibilityBindingState.ACTIVE_BOUND
            isListedInActiveManager && isAccessibilitySettingEnabled -> AccessibilityBindingState.ACTIVE_BOUND
            isListedInSecureSettings -> AccessibilityBindingState.ENABLED_BUT_UNBOUND
            else -> AccessibilityBindingState.NOT_ENABLED
        }
    }

    private fun isListedInAccessibilityManager(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val enabledList = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            val expectedPkg = context.packageName
            val expectedClass = ShortsBlockerService::class.java.name
            enabledList.any { info ->
                val svcInfo = info.resolveInfo?.serviceInfo
                svcInfo != null && svcInfo.packageName == expectedPkg && svcInfo.name == expectedClass
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isAccessibilityGloballyEnabled(context: Context): Boolean {
        return try {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
            ) == 1
        } catch (_: Exception) {
            false
        }
    }

    private fun isListedInSecureSettings(context: Context): Boolean {
        return try {
            val enabledServicesSetting = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false

            val expected = ComponentName(context, ShortsBlockerService::class.java)
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServicesSetting)

            while (splitter.hasNext()) {
                val component = ComponentName.unflattenFromString(splitter.next())
                if (component != null && component == expected) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }
}
