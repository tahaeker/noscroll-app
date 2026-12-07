package com.noscroll.app.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.noscroll.app.data.AppLanguage
import com.noscroll.app.data.FeedbackCategory
import java.util.Calendar

@Immutable
data class AppStrings(
    val isEnglish: Boolean,
    val localBadge: String,
    // 4 İkonsuz Sekme
    val tabOverview: String,
    val tabPlatforms: String,
    val tabDevice: String,
    val tabMore: String,
    // Koruma Ekranı
    val statusActive: String,
    val statusPaused: String,
    val statusRebind: String,
    val statusInactive: String,
    val descActive: (Int) -> String,
    val descPaused: String,
    val descRebind: String,
    val descInactive: String,
    val descReconnectDisabled: String,
    val ctaPause: (Int) -> String,
    val ctaResume: String,
    val ctaRebind: String,
    val ctaEnable: String,
    val minuteUnit: String,
    val savedTimeLabel: String,
    val perSessionHint: String,
    val todayLabel: String,
    val totalSessionsLabel: String,
    val deviceSetupLabel: (Int) -> String,
    val setupAction: String,
    val guideSuffix: String,
    // Platformlar Ekranı
    val platformsTitle: String,
    val platformsSubtitle: String,
    val sessionsWord: String,
    val ytSub: (Long) -> String,
    val igSub: (Long) -> String,
    val brSub: (Long) -> String,
    val ttSub: (Long) -> String,
    val platformsPrivacyNote: String,
    // Cihaz Ekranı
    val deviceTitle: String,
    val stepA11yTitle: String,
    val stepA11yActive: String,
    val stepA11yRebind: (String) -> String,
    val stepA11yPath: (String) -> String,
    val stepNotifTitle: String,
    val stepNotifSub: String,
    val stepBatteryTitle: String,
    val badgeBound: String,
    val badgeRebind: String,
    val badgeReady: String,
    val badgeSetup: String,
    val batteryReadyDesc: String,
    val batteryUnrestrictedBtn: String,
    val batteryPermissionBtn: String,
    val zeroInternetTitle: String,
    val zeroInternetDesc: (String) -> String,
    // Diğer Sekmesi (Uygulama Ayarları & Görüş)
    val moreTitle: String,
    val subTabApp: String,
    val subTabFeedback: String,
    val languageLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeDark: String,
    val themeLight: String,
    val optionalBadge: String,
    val hideNotificationLabel: String,
    val hideNotificationSub: String,
    val resetMetricsTitle: String,
    val resetMetricsSub: String,
    val resetBtn: String,
    val resetDialogTitle: String,
    val resetDialogBody: String,
    val cancelBtn: String,
    val confirmResetBtn: String,
    val feedbackTitle: String,
    val feedbackSubjectLabel: String,
    val feedbackSubjectHint: String,
    val feedbackDescLabel: String,
    val feedbackDescHint: String,
    val includeStatsLabel: String,
    val sendGmailBtn: String,
    val exportStatsOnlyBtn: String,
    val categoryShortLabel: (FeedbackCategory) -> String,
    // Erişilebilirlik Rehber Sheet
    val guideRebindTitle: String,
    val guideSetupTitle: String,
    val guideRebindDesc: String,
    val guideSetupDesc: String,
    val guideTargetPath: (String) -> String,
    val guideRestrictedBtn: String,
    val guideGoSettingsBtn: String,
    // Koruma Alt Sekmeleri & Ekran Süresi
    val subTabShield: String,
    val subTabScreenTime: String,
    val usagePeriodToday: String,
    val usagePeriodYesterday: String,
    val usagePeriodSevenDays: String,
    val usageHeroToday: String,
    val usageHeroYesterday: String,
    val usageHeroSevenDayAvg: String,
    val usageWeekTotalLabel: (String) -> String,
    val usageYesterdayRef: (String) -> String,
    val usageAvgAxisLabel: (String) -> String,
    val usageTapDayHint: String,
    val usageClearDaySelection: String,
    val usageAppsHeader: String,
    val usageAppsWeekSuffix: String,
    val usageLaunchesLabel: (Int) -> String,
    val usageProtectedBadge: String,
    val usageShowAllApps: (Int) -> String,
    val usageShowLessApps: String,
    val usageEmptyTitle: String,
    val usageEmptyDesc: String,
    val usagePermTitle: String,
    val usagePermDesc: String,
    val usagePermPrivacy: String,
    val usagePermCta: String,
    val usageDetailToday: String,
    val usageDetailAvg: String,
    val usageDetailOpens: String,
    val usageDetailLastSevenDays: String,
    val usageDetailProtected: (Long) -> String,
    val usageDetailFooter: String,
    val usageRefreshing: String,
    val usageRefreshAction: String,
    val dayShortName: (Int) -> String,
    val dayFullLabel: (dayOfWeek: Int, dayOfMonth: Int, monthIndex: Int) -> String,
)

val TurkishAppStrings = AppStrings(
    isEnglish = false,
    localBadge = "100% Yerel",
    tabOverview = "Koruma",
    tabPlatforms = "Platform",
    tabDevice = "Cihaz",
    tabMore = "Diğer",
    statusActive = "Koruma Aktif",
    statusPaused = "Mola Aktif",
    statusRebind = "Bağlantı Yenilenmeli",
    statusInactive = "Koruma Kapalı",
    descActive = { count -> "$count platformda kısa dikey videolar yerel olarak engelleniyor." },
    descPaused = "Koruma geçici olarak duraklatıldı. Süre dolunca otomatik devam eder.",
    descRebind = "Erişilebilirlik ayarda açık ama sistem bağı kopmuş. Kapatıp tekrar açın.",
    descInactive = "Shorts ve Reels akışlarını engellemek için Erişilebilirlik iznini aç.",
    descReconnectDisabled = "Koruma kapanmış görünüyor (güncelleme veya pil yöneticisi kapatmış olabilir). Tekrar açman yeterli; ayarların korunur.",
    ctaPause = { mins -> "$mins Dk Mola Ver" },
    ctaResume = "Korumayı Sürdür",
    ctaRebind = "Bağlantıyı Yenile",
    ctaEnable = "Korumayı Etkinleştir",
    minuteUnit = "dk",
    savedTimeLabel = "Kurtarılan zaman",
    perSessionHint = "~30 sn / oturum",
    todayLabel = "Bugün",
    totalSessionsLabel = "Toplam oturum",
    deviceSetupLabel = { done -> "Cihaz kurulumu ($done/3)" },
    setupAction = "Ayarla",
    guideSuffix = "rehberi",
    platformsTitle = "Korunan platformlar",
    platformsSubtitle = "Yalnızca açık uygulamalar OS paket filtresiyle dinlenir; diğer uygulamalarda pil harcanmaz.",
    sessionsWord = "oturum",
    ytSub = { c -> "Shorts sekmesi ve oynatıcı • $c oturum" },
    igSub = { c -> "Hikayeler korunur, Reels engellenir • $c oturum" },
    brSub = { c -> "Chrome, Brave, Samsung, Firefox, Edge • $c oturum" },
    ttSub = { c -> "Dikey video akışı ve Sizin İçin • $c oturum" },
    platformsPrivacyNote = "İnternet izni yok • Şifre alanları asla okunmaz.",
    deviceTitle = "Cihaz ve kurulum",
    stepA11yTitle = "Erişilebilirlik servisi",
    stepA11yActive = "Servis bağlı ve aktif çalışıyor.",
    stepA11yRebind = { path -> "Ayar açık ama bağ kopmuş ($path)." },
    stepA11yPath = { path -> "Yol: $path" },
    stepNotifTitle = "Ön plan bildirimi",
    stepNotifSub = "Sistemin arka plan servisini durdurmasını önler.",
    stepBatteryTitle = "Pil optimizasyonu",
    badgeBound = "Bağlı",
    badgeRebind = "Yenile",
    badgeReady = "Hazır",
    badgeSetup = "Ayarla",
    batteryReadyDesc = "Pil optimizasyonu kapalı. Servis arka planda kesintisiz çalışmaya hazır.",
    batteryUnrestrictedBtn = "Pil: Kısıtsız",
    batteryPermissionBtn = "Pil İzni",
    zeroInternetTitle = "Sıfır İnternet İzni",
    zeroInternetDesc = { ver -> "INTERNET izni yoktur. Veriler cihazdan dışarı çıkmaz (v$ver)." },
    moreTitle = "Diğer",
    subTabApp = "Uygulama",
    subTabFeedback = "Görüş",
    languageLabel = "Uygulama dili",
    themeLabel = "Görünüm teması",
    themeSystem = "Sistem",
    themeDark = "Koyu",
    themeLight = "Açık",
    optionalBadge = "Opsiyonel",
    hideNotificationLabel = "Kalıcı bildirimi gizle",
    hideNotificationSub = "Durum çubuğundaki koruma bildirimini kaldırır. Xiaomi/MIUI'de servis daha sık durabilir.",
    resetMetricsTitle = "Sayaçları sıfırla",
    resetMetricsSub = "Toplam, günlük ve platform sayaçlarını temizler.",
    resetBtn = "Sıfırla",
    resetDialogTitle = "Sayaçlar sıfırlansın mı?",
    resetDialogBody = "Tüm engellenen oturum ve kurtarılan süre verileri cihazdan kalıcı olarak sıfırlanacak.",
    cancelBtn = "Vazgeç",
    confirmResetBtn = "Sıfırla",
    feedbackTitle = "İstek ve Görüşler",
    feedbackSubjectLabel = "Başlık",
    feedbackSubjectHint = "Örn: YouTube Shorts önerisi",
    feedbackDescLabel = "Açıklama",
    feedbackDescHint = "İsteğini veya karşılaştığın durumu yaz...",
    includeStatsLabel = "Anonim istatistik özetini ekle",
    sendGmailBtn = "Gmail ile Gönder",
    exportStatsOnlyBtn = "Sadece İstatistik Raporunu Gmail'e Aktar",
    categoryShortLabel = { cat ->
        when (cat) {
            FeedbackCategory.FEATURE_REQUEST -> "Özellik"
            FeedbackCategory.BUG_REPORT -> "Hata"
            FeedbackCategory.GENERAL -> "Genel"
        }
    },
    guideRebindTitle = "Erişilebilirlik Bağlantısını Yenile",
    guideSetupTitle = "Erişilebilirlik Kurulumu",
    guideRebindDesc = "NoScroll ayarlarda açık görünüyor ancak güncelleme veya pil yönetimi sonrası bağlantı kopmuş. Anahtarı kapatıp tekrar açmanız yeterli.",
    guideSetupDesc = "Önce doğrudan NoScroll sayfası denenir; açılmazsa aşağıdaki menü yolunu izleyin.",
    guideTargetPath = { path -> "Hedef yol: $path" },
    guideRestrictedBtn = "Uygulama Bilgisi'ni Aç →",
    guideGoSettingsBtn = "Erişilebilirlik Ayarlarına Git",
    subTabShield = "Koruma",
    subTabScreenTime = "Ekran Süresi",
    usagePeriodToday = "Bugün",
    usagePeriodYesterday = "Dün",
    usagePeriodSevenDays = "7 Gün",
    usageHeroToday = "BUGÜN",
    usageHeroYesterday = "DÜN",
    usageHeroSevenDayAvg = "GÜNLÜK ORT. • 7 GÜN",
    usageWeekTotalLabel = { formatted -> "7g toplam $formatted" },
    usageYesterdayRef = { formatted -> "Dün $formatted" },
    usageAvgAxisLabel = { avg -> "ort. $avg" },
    usageTapDayHint = "O günü incelemek için sütuna dokun",
    usageClearDaySelection = "7 güne dön",
    usageAppsHeader = "Uygulamalar",
    usageAppsWeekSuffix = "7g toplam",
    usageLaunchesLabel = { count -> "$count açılış" },
    usageProtectedBadge = "Korunuyor",
    usageShowAllApps = { remaining -> "Tüm uygulamaları göster (+$remaining)" },
    usageShowLessApps = "Daha az göster",
    usageEmptyTitle = "Henüz kullanım kaydı yok",
    usageEmptyDesc = "Bu dönem için kaydedilmiş uygulama etkinliği bulunamadı.",
    usagePermTitle = "Ekran süreni sade biçimde gör",
    usagePermDesc = "Hangi uygulamaya ne kadar vakit ayırdığını günlük ve 7 günlük olarak hesaplamak için Android Kullanım Erişimi izni gerekir.",
    usagePermPrivacy = "Veriler yalnızca cihazında hesaplanır • İnternet izni yok",
    usagePermCta = "Kullanım Erişimini Aç",
    usageDetailToday = "Bugün",
    usageDetailAvg = "7g Ort.",
    usageDetailOpens = "Açılış (7g)",
    usageDetailLastSevenDays = "Son 7 gün",
    usageDetailProtected = { blocked ->
        if (blocked > 0L) {
            "NoScroll koruması aktif • $blocked kısa video engellendi"
        } else {
            "NoScroll koruması bu uygulamada aktif"
        }
    },
    usageDetailFooter = "Tüm kullanım verileri %100 yerel olarak hesaplanır.",
    usageRefreshing = "Güncelleniyor...",
    usageRefreshAction = "Yenile",
    dayShortName = { dow ->
        when (dow) {
            Calendar.MONDAY -> "Pzt"
            Calendar.TUESDAY -> "Sal"
            Calendar.WEDNESDAY -> "Çar"
            Calendar.THURSDAY -> "Per"
            Calendar.FRIDAY -> "Cum"
            Calendar.SATURDAY -> "Cmt"
            else -> "Paz"
        }
    },
    dayFullLabel = { dow, dom, monthIdx ->
        val dayName = when (dow) {
            Calendar.MONDAY -> "Pzt"
            Calendar.TUESDAY -> "Sal"
            Calendar.WEDNESDAY -> "Çar"
            Calendar.THURSDAY -> "Per"
            Calendar.FRIDAY -> "Cum"
            Calendar.SATURDAY -> "Cmt"
            else -> "Paz"
        }
        val months = arrayOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
        val m = months.getOrElse(monthIdx) { "" }
        "$dayName, $dom $m"
    },
)

val EnglishAppStrings = AppStrings(
    isEnglish = true,
    localBadge = "100% Local",
    tabOverview = "Shield",
    tabPlatforms = "Apps",
    tabDevice = "Device",
    tabMore = "More",
    statusActive = "Shield Active",
    statusPaused = "Paused",
    statusRebind = "Reconnect Needed",
    statusInactive = "Shield Off",
    descActive = { count -> "Blocking vertical short feeds locally across $count platforms." },
    descPaused = "Protection is temporarily paused and resumes automatically.",
    descRebind = "Accessibility is enabled in settings, but the system binding dropped. Toggle it off and on.",
    descInactive = "Enable the Accessibility service to block Shorts and Reels locally.",
    descReconnectDisabled = "Protection looks turned off (an update or battery manager may have disabled it). Just turn it back on — your settings are kept.",
    ctaPause = { mins -> "Pause for ${mins}m" },
    ctaResume = "Resume Shield",
    ctaRebind = "Reconnect Service",
    ctaEnable = "Enable Shield",
    minuteUnit = "m",
    savedTimeLabel = "Time reclaimed",
    perSessionHint = "~30s / session",
    todayLabel = "Today",
    totalSessionsLabel = "Total sessions",
    deviceSetupLabel = { done -> "Device setup ($done/3)" },
    setupAction = "Setup",
    guideSuffix = "guide",
    platformsTitle = "Protected platforms",
    platformsSubtitle = "Only enabled apps are monitored via Android OS package filtering for minimal battery use.",
    sessionsWord = "sessions",
    ytSub = { c -> "Shorts tab & player • $c sessions" },
    igSub = { c -> "Stories stay safe, Reels blocked • $c sessions" },
    brSub = { c -> "Chrome, Brave, Samsung, Firefox, Edge • $c sessions" },
    ttSub = { c -> "Vertical feed & For You • $c sessions" },
    platformsPrivacyNote = "Zero internet permission • Password fields are never read.",
    deviceTitle = "Device & setup",
    stepA11yTitle = "Accessibility service",
    stepA11yActive = "Service is bound and actively protecting.",
    stepA11yRebind = { path -> "Enabled in settings but unbound ($path)." },
    stepA11yPath = { path -> "Path: $path" },
    stepNotifTitle = "Foreground notification",
    stepNotifSub = "Prevents Android from terminating the background service.",
    stepBatteryTitle = "Battery optimization",
    badgeBound = "Active",
    badgeRebind = "Fix",
    badgeReady = "Ready",
    badgeSetup = "Setup",
    batteryReadyDesc = "Battery optimization is disabled. Protection can run reliably in the background.",
    batteryUnrestrictedBtn = "Unrestricted ✓",
    batteryPermissionBtn = "Allow Battery",
    zeroInternetTitle = "Zero Internet Permission",
    zeroInternetDesc = { ver -> "No INTERNET permission in manifest. All data stays on device (v$ver)." },
    moreTitle = "More",
    subTabApp = "App",
    subTabFeedback = "Feedback",
    languageLabel = "App language",
    themeLabel = "Appearance",
    themeSystem = "System",
    themeDark = "Dark",
    themeLight = "Light",
    optionalBadge = "Optional",
    hideNotificationLabel = "Hide persistent notification",
    hideNotificationSub = "Removes the ongoing protection notification. On Xiaomi/MIUI the service may stop more often.",
    resetMetricsTitle = "Reset counters",
    resetMetricsSub = "Clears total, daily, and per-platform session counts.",
    resetBtn = "Reset",
    resetDialogTitle = "Reset all counters?",
    resetDialogBody = "All locally recorded session counts and reclaimed time stats will be permanently cleared.",
    cancelBtn = "Cancel",
    confirmResetBtn = "Reset",
    feedbackTitle = "Feedback & Requests",
    feedbackSubjectLabel = "Subject",
    feedbackSubjectHint = "e.g. YouTube Shorts suggestion",
    feedbackDescLabel = "Details",
    feedbackDescHint = "Share your feature idea or issue...",
    includeStatsLabel = "Attach anonymous stats summary",
    sendGmailBtn = "Send via Gmail",
    exportStatsOnlyBtn = "Export Stats Report to Gmail",
    categoryShortLabel = { cat ->
        when (cat) {
            FeedbackCategory.FEATURE_REQUEST -> "Feature"
            FeedbackCategory.BUG_REPORT -> "Bug"
            FeedbackCategory.GENERAL -> "General"
        }
    },
    guideRebindTitle = "Reconnect Accessibility",
    guideSetupTitle = "Accessibility Setup",
    guideRebindDesc = "NoScroll appears ON in settings, but Android dropped its binding after an update or battery kill. Toggle it off and back on.",
    guideSetupDesc = "We'll try opening NoScroll's service screen directly, or follow the menu path below.",
    guideTargetPath = { path -> "Menu path: $path" },
    guideRestrictedBtn = "Open App Info →",
    guideGoSettingsBtn = "Open Accessibility Settings",
    subTabShield = "Shield",
    subTabScreenTime = "Screen Time",
    usagePeriodToday = "Today",
    usagePeriodYesterday = "Yesterday",
    usagePeriodSevenDays = "7 Days",
    usageHeroToday = "TODAY",
    usageHeroYesterday = "YESTERDAY",
    usageHeroSevenDayAvg = "DAILY AVG • 7 DAYS",
    usageWeekTotalLabel = { formatted -> "7d total $formatted" },
    usageYesterdayRef = { formatted -> "Yesterday $formatted" },
    usageAvgAxisLabel = { avg -> "avg $avg" },
    usageTapDayHint = "Tap any bar to inspect that day",
    usageClearDaySelection = "All 7 days",
    usageAppsHeader = "Applications",
    usageAppsWeekSuffix = "7d total",
    usageLaunchesLabel = { count -> if (count == 1) "1 open" else "$count opens" },
    usageProtectedBadge = "Protected",
    usageShowAllApps = { remaining -> "Show all apps (+$remaining)" },
    usageShowLessApps = "Show less",
    usageEmptyTitle = "No usage recorded yet",
    usageEmptyDesc = "No launchable app activity was found for this period.",
    usagePermTitle = "See your screen time clearly",
    usagePermDesc = "Android Usage Access is required to calculate daily and 7-day time spent per app.",
    usagePermPrivacy = "Computed strictly on-device • Zero internet permission",
    usagePermCta = "Enable Usage Access",
    usageDetailToday = "Today",
    usageDetailAvg = "7d Avg",
    usageDetailOpens = "Opens (7d)",
    usageDetailLastSevenDays = "Last 7 days",
    usageDetailProtected = { blocked ->
        if (blocked > 0L) {
            "NoScroll shield active • $blocked short sessions blocked"
        } else {
            "NoScroll shield is active for this app"
        }
    },
    usageDetailFooter = "All screen time stats are computed 100% locally on your device.",
    usageRefreshing = "Refreshing...",
    usageRefreshAction = "Refresh",
    dayShortName = { dow ->
        when (dow) {
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> "Sun"
        }
    },
    dayFullLabel = { dow, dom, monthIdx ->
        val dayName = when (dow) {
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> "Sun"
        }
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = months.getOrElse(monthIdx) { "" }
        "$dayName, $m $dom"
    },
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.EN) EnglishAppStrings else TurkishAppStrings

val LocalAppStrings = staticCompositionLocalOf { TurkishAppStrings }

object Strings {
    val current: AppStrings
        @Composable get() = LocalAppStrings.current
}
