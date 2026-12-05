package com.noscroll.app.service.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.noscroll.app.R
import com.noscroll.app.data.AppSettings
import com.noscroll.app.service.ShortsBlockerService
import com.noscroll.app.ui.MainActivity

/**
 * Android Hızlı Ayarlar (Quick Settings) Kutucuğu.
 * Tek süreçli AppSettings üzerinden korumayı anında 15 dakika duraklatır veya devam ettirir.
 */
@RequiresApi(Build.VERSION_CODES.N)
class NoScrollTileService : TileService() {

    companion object {
        private const val PAUSE_DURATION_MS = 15 * 60 * 1000L

        fun requestTileRefresh(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    requestListeningState(
                        context.applicationContext,
                        ComponentName(context.applicationContext, NoScrollTileService::class.java),
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    private lateinit var appSettings: AppSettings

    override fun onCreate() {
        super.onCreate()
        appSettings = AppSettings.getInstance(this)
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()

        val isServiceEnabled = MainActivity.isAccessibilityServiceEnabled(this, ShortsBlockerService::class.java)
        if (!isServiceEnabled) {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    this, 0, intent, PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }

        if (appSettings.isPaused) {
            appSettings.resumeProtection()
        } else {
            appSettings.pauseForDuration(PAUSE_DURATION_MS)
        }

        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isServiceEnabled = MainActivity.isAccessibilityServiceEnabled(this, ShortsBlockerService::class.java)

        when {
            !isServiceEnabled -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.label = getString(R.string.app_name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "İzin Gerekli"
                }
            }
            appSettings.isPaused -> {
                tile.state = Tile.STATE_INACTIVE
                tile.label = getString(R.string.app_name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "15 Dk Duraklatıldı"
                }
            }
            else -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = getString(R.string.app_name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Koruma Aktif"
                }
            }
        }

        tile.updateTile()
    }
}
