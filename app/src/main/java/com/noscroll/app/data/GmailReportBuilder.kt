package com.noscroll.app.data

import com.noscroll.app.ui.DeviceOemHelper
import java.util.Calendar
import java.util.Locale

/**
 * Feedback and anonymous statistics report recipient configuration.
 */
object FeedbackConfig {
    const val RECIPIENT_EMAIL: String = "noscrollfeedback@gmail.com"
}

enum class FeedbackCategory(val code: String, val label: String) {
    FEATURE_REQUEST("feature", "Özellik İsteği"),
    BUG_REPORT("bug", "Hata Bildirimi"),
    GENERAL("general", "Genel Görüş"),
}

data class EmailDraft(
    val recipient: String,
    val subject: String,
    val body: String,
)

/**
 * Kaydedilen odak istatistiklerini ve "İstek ve Görüşler" bildirimlerini
 * hem insan okunabilir hem de gelecekte otomatik genel istatistik çıkarımına uygun
 * (parse edilebilir JSON bloklu, sıfır kişisel verili) Gmail taslaklarına dönüştürür.
 */
object GmailReportBuilder {

    const val STATS_BLOCK_START = "--- NOSCROLL_STATS_V1 ---"
    const val STATS_BLOCK_END = "--- END_NOSCROLL_STATS ---"

    fun buildStatsReport(
        metrics: AppSettings.MetricsSnapshot,
        config: AppSettings.ConfigSnapshot,
        oemFamily: DeviceOemHelper.OemFamily,
        sdkInt: Int,
        appVersion: String,
        dateIso: String = currentDateIso(),
        recipient: String = FeedbackConfig.RECIPIENT_EMAIL,
    ): EmailDraft {
        val savedSec = MetricsFormatter.calculateSavedSeconds(metrics.totalBlockedSessions)
        val savedLabel = MetricsFormatter.formatSavedTime(metrics.totalBlockedSessions)

        val subject = "[NoScroll İstatistik] v$appVersion | ${oemFamily.name} | API $sdkInt | $dateIso"

        val body = buildString {
            appendLine("NoScroll Kullanım & Odak İstatistik Raporu")
            appendLine("==========================================")
            appendLine("Tarih: $dateIso")
            appendLine("Uygulama Sürümü: v$appVersion")
            appendLine("Cihaz Ailesi / Android API: ${oemFamily.name} / API $sdkInt")
            appendLine()
            appendLine("Özet Metrikler")
            appendLine("- Toplam Engellenen Oturum: ${metrics.totalBlockedSessions}")
            appendLine("- Bugünkü Oturum: ${metrics.todayBlockedSessions}")
            appendLine("- Tahmini Kurtarılan Süre: $savedLabel ($savedSec sn)")
            appendLine()
            appendLine("Platform Kırılımı (Oturum)")
            appendLine("- YouTube Shorts: ${metrics.youtubeBlocked} (Durum: ${flagLabel(config.youtubeEnabled)})")
            appendLine("- Instagram Reels: ${metrics.instagramBlocked} (Durum: ${flagLabel(config.instagramEnabled)})")
            appendLine("- Web Tarayıcıları: ${metrics.browserBlocked} (Durum: ${flagLabel(config.browserEnabled)})")
            appendLine("- TikTok: ${metrics.tiktokBlocked} (Durum: ${flagLabel(config.tiktokEnabled)})")
            appendLine()
            appendLine("Not: Bu rapor yalnızca anonim sayaçları içerir; kişisel içerik veya geçmiş barındırmaz.")
            appendLine()
            append(buildParseableJsonBlock(metrics, config, oemFamily, sdkInt, appVersion, dateIso, savedSec))
        }.trimEnd()

        return EmailDraft(
            recipient = recipient.trim(),
            subject = subject,
            body = body,
        )
    }

    fun buildFeedbackReport(
        category: FeedbackCategory,
        title: String,
        description: String,
        includeStats: Boolean,
        metrics: AppSettings.MetricsSnapshot,
        config: AppSettings.ConfigSnapshot,
        oemFamily: DeviceOemHelper.OemFamily,
        sdkInt: Int,
        appVersion: String,
        dateIso: String = currentDateIso(),
        recipient: String = FeedbackConfig.RECIPIENT_EMAIL,
    ): EmailDraft {
        val cleanTitle = title.trim().ifEmpty { category.label }.take(80)
        val cleanDesc = description.trim().ifEmpty { "(Açıklama girilmedi)" }
        val subject = "[NoScroll Görüş - ${category.label}] $cleanTitle | v$appVersion"

        val body = buildString {
            appendLine("NoScroll İstek & Görüş Bildirimi")
            appendLine("================================")
            appendLine("Kategori: ${category.label} (${category.code})")
            appendLine("Başlık: $cleanTitle")
            appendLine("Tarih: $dateIso")
            appendLine("Sürüm / Cihaz: v$appVersion | ${oemFamily.name} | API $sdkInt")
            appendLine()
            appendLine("Açıklama:")
            appendLine(cleanDesc)

            if (includeStats) {
                val savedSec = MetricsFormatter.calculateSavedSeconds(metrics.totalBlockedSessions)
                appendLine()
                append(buildParseableJsonBlock(metrics, config, oemFamily, sdkInt, appVersion, dateIso, savedSec))
            }
        }.trimEnd()

        return EmailDraft(
            recipient = recipient.trim(),
            subject = subject,
            body = body,
        )
    }

    internal fun buildParseableJsonBlock(
        metrics: AppSettings.MetricsSnapshot,
        config: AppSettings.ConfigSnapshot,
        oemFamily: DeviceOemHelper.OemFamily,
        sdkInt: Int,
        appVersion: String,
        dateIso: String,
        savedSec: Long,
    ): String {
        val safeVer = appVersion.replace("\"", "")
        val safeDate = dateIso.replace("\"", "")
        val json = """{"schema":1,"appVersion":"$safeVer","oem":"${oemFamily.name}","sdk":$sdkInt,"date":"$safeDate","total":${metrics.totalBlockedSessions},"today":${metrics.todayBlockedSessions},"savedSec":$savedSec,"yt":${metrics.youtubeBlocked},"ig":${metrics.instagramBlocked},"br":${metrics.browserBlocked},"tt":${metrics.tiktokBlocked},"enabled":{"yt":${config.youtubeEnabled},"ig":${config.instagramEnabled},"br":${config.browserEnabled},"tt":${config.tiktokEnabled}}}"""
        return "$STATS_BLOCK_START\n$json\n$STATS_BLOCK_END"
    }

    private fun flagLabel(enabled: Boolean): String = if (enabled) "Açık" else "Kapalı"

    fun currentDateIso(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }
}
