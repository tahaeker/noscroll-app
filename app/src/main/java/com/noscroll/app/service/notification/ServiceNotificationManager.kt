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
 */
object ServiceNotificationManager {

    private const val TAG = "ServiceNotificationMgr"
    private const val NOTIFICATION_CHANNEL_ID = "noscroll_protection_channel"
    private const val NOTIFICATION_ID = 1001

    /**
     * Servisi ön plana yükseltmeyi güvenli şekilde dener.
     * Android 12+/14 arka plan kısıtlaması (ForegroundServiceStartNotAllowedException vb.)
     * oluşursa exception yakalanır; AccessibilityService sistem bağı ile çalışmaya devam eder.
     */
    fun startForegroundProtection(service: Service) {
        try {
            val channelId = NOTIFICATION_CHANNEL_ID
            val channelName = "NoScroll Koruma Servisi"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    channelName,
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Shorts ve Reels engelleyici servisin arka planda kesintisiz çalışmasını sağlar."
                    setShowBadge(false)
                }
                val manager = service.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }

            val pendingIntent = PendingIntent.getActivity(
                service,
                0,
                Intent(service, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )

            val notification: Notification = NotificationCompat.Builder(service, channelId)
                .setContentTitle("NoScroll Koruması Aktif")
                .setContentText("Shorts ve Reels akışları yerel olarak korunuyor.")
                .setSmallIcon(R.drawable.ic_brand_mark)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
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
}
