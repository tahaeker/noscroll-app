package com.noscroll.app.service.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.noscroll.app.R
import com.noscroll.app.ui.MainActivity

/**
 * Erişilebilirlik servisinin arka plan dayanıklılığı için sessiz Ön Plan Bildirimi yöneticisi.
 * Android 14 (API 34+) FOREGROUND_SERVICE_TYPE_SPECIAL_USE tip güvenliği ve crash koruması içerir.
 *
 * Bildirim, dikkat dağıtmaması için IMPORTANCE_MIN kanalında yayınlanır (durum çubuğunda ikon yok,
 * bildirim gölgesinin en altında sessizce durur). Kullanıcı tamamen gizlemeyi seçerse [hidden] true
 * geçilir; servis o zaman foreground'dan çıkarılır ama system_server bağı ile çalışmaya devam eder.
 */
object ServiceNotificationManager {

    private const val TAG = "ServiceNotificationMgr"

    // Eski LOW öncelikli kanal; importance kanal oluşturulduktan sonra değiştirilemediği için
    // yeni bir MIN kanalına geçilir ve eski kanal temizlenir.
    private const val LEGACY_CHANNEL_ID = "noscroll_protection_channel"
    private const val NOTIFICATION_CHANNEL_ID = "noscroll_protection_channel_min"
    private const val NOTIFICATION_ID = 1001

    /**
     * Servisi ön plana yükseltmeyi güvenli şekilde dener.
     * Android 12+/14 arka plan kısıtlaması (ForegroundServiceStartNotAllowedException vb.)
     * oluşursa exception yakalanır; AccessibilityService sistem bağı ile çalışmaya devam eder.
     *
     * @param hidden true ise foreground bildirimi hiç gösterilmez (kullanıcı tercihi).
     */
    fun startForegroundProtection(service: Service, hidden: Boolean = false) {
        if (hidden) {
            stopForegroundNotification(service)
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = service.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                // Eski LOW kanalını temizle (importance kanal oluşturulduktan sonra değiştirilemez).
                try {
                    manager?.deleteNotificationChannel(LEGACY_CHANNEL_ID)
                } catch (_: Exception) {
                }
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "NoScroll Koruma Servisi",
                    NotificationManager.IMPORTANCE_MIN,
                ).apply {
                    description = "Shorts ve Reels engelleyici servisin arka planda kesintisiz çalışmasını sağlar."
                    setShowBadge(false)
                }
                manager?.createNotificationChannel(channel)
            }

            val pendingIntent = PendingIntent.getActivity(
                service,
                0,
                Intent(service, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )

            val notification: Notification = NotificationCompat.Builder(service, NOTIFICATION_CHANNEL_ID)
                .setContentTitle("NoScroll Koruması Aktif")
                .setContentText("Shorts ve Reels akışları yerel olarak korunuyor.")
                .setSmallIcon(R.drawable.ic_brand_mark)
                .setOngoing(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(pendingIntent)
                .build()

            val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }

            ServiceCompat.startForeground(
                service,
                NOTIFICATION_ID,
                notification,
                foregroundServiceType,
            )
        } catch (e: Exception) {
            // AccessibilityService zaten system_server tarafından bağlandığı için
            // FGS başlatılamasa bile servisin çöküp kapanması kesinlikle önlenir.
            Log.w(TAG, "Foreground bildirimi başlatılamadı; servis standart bağ ile devam ediyor: ${e.message}")
        }
    }

    /** Ön plan bildirimini kaldırır; servis AccessibilityService bağı ile çalışmaya devam eder. */
    fun stopForegroundNotification(service: Service) {
        try {
            ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            Log.w(TAG, "Ön plan bildirimi kaldırılamadı: ${e.message}")
        }
    }
}
