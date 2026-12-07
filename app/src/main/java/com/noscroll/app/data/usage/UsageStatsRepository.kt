package com.noscroll.app.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android UsageStatsManager ve PackageManager (<queries>) bağdaştırıcısı.
 * Tüm disk / IPC / bitmap işlemleri Dispatchers.IO üzerinde çalışır.
 */
class UsageStatsRepository(private val appContext: Context) {

    data class LoadedUsageBundle(
        val report: WeeklyUsageReport,
        val appLabels: Map<String, String>,
    )

    companion object {
        // UsageEvents.Event sabitleri (API 24-34 arası güvenli tamsayı karşılıkları)
        private const val EVENT_ACTIVITY_RESUMED = 1       // MOVE_TO_FOREGROUND / ACTIVITY_RESUMED
        private const val EVENT_ACTIVITY_PAUSED = 2        // MOVE_TO_BACKGROUND / ACTIVITY_PAUSED
        private const val EVENT_SCREEN_INTERACTIVE = 15
        private const val EVENT_SCREEN_NON_INTERACTIVE = 16
        private const val EVENT_KEYGUARD_SHOWN = 17
        private const val EVENT_ACTIVITY_STOPPED = 23      // API 29+
        private const val EVENT_DEVICE_SHUTDOWN = 26       // API 29+

        private const val ICON_SIZE_PX = 96
        private const val ICON_CACHE_MAX_ENTRIES = 64
    }

    private val iconCache = LruCache<String, ImageBitmap>(ICON_CACHE_MAX_ENTRIES)

    suspend fun loadWeeklyUsage(nowMs: Long = System.currentTimeMillis()): LoadedUsageBundle =
        withContext(Dispatchers.IO) {
            val dayWindows = UsageSessionAggregator.buildLastDayWindows(nowMs = nowMs, dayCount = 7)
            val appLabels = resolveLaunchableUserApps()
            val includedPackages = appLabels.keys

            val queryStartMs = (dayWindows.first().startMs - UsageSessionAggregator.LOOKBACK_MS)
                .coerceAtLeast(0L)
            val rawEvents = queryRawEvents(startMs = queryStartMs, endMs = nowMs)

            val report = UsageSessionAggregator.aggregate(
                events = rawEvents,
                dayWindows = dayWindows,
                includedPackages = includedPackages,
                nowMs = nowMs,
            )

            LoadedUsageBundle(
                report = report,
                appLabels = appLabels,
            )
        }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            try {
                val drawable = appContext.packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
                val imageBitmap = bitmap.asImageBitmap()
                iconCache.put(packageName, imageBitmap)
                imageBitmap
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    /**
     * QUERY_ALL_PACKAGES kullanmadan yalnızca <queries> ile izin verilen başlatılabilir
     * kullanıcı uygulamalarını (CATEGORY_LAUNCHER - CATEGORY_HOME) çözer.
     */
    private fun resolveLaunchableUserApps(): Map<String, String> {
        val pm = appContext.packageManager
        val homePackages = HashSet<String>()
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val homeResolves = queryActivitiesCompat(pm, homeIntent)
            for (info in homeResolves) {
                info.activityInfo?.packageName?.let { homePackages.add(it) }
            }
        } catch (_: Exception) {
        }

        val labels = LinkedHashMap<String, String>()
        try {
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val launcherResolves = queryActivitiesCompat(pm, launcherIntent)
            for (info in launcherResolves) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg in homePackages) continue
                if (!labels.containsKey(pkg)) {
                    val label = try {
                        info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    labels[pkg] = label.ifEmpty { fallbackAppName(pkg) }
                }
            }
        } catch (_: Exception) {
        }
        return labels
    }

    @Suppress("DEPRECATION")
    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        pm.queryIntentActivities(intent, 0)

    private fun queryRawEvents(startMs: Long, endMs: Long): List<RawUsageEvent> {
        val manager = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val usageEvents = try {
            manager.queryEvents(startMs, endMs)
        } catch (_: Exception) {
            return emptyList()
        } ?: return emptyList()

        val result = ArrayList<RawUsageEvent>(512)
        val cursor = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            if (!usageEvents.getNextEvent(cursor)) break
            val mappedType = when (cursor.eventType) {
                EVENT_ACTIVITY_RESUMED -> RawUsageEventType.ACTIVITY_RESUMED
                EVENT_ACTIVITY_PAUSED -> RawUsageEventType.ACTIVITY_PAUSED
                EVENT_ACTIVITY_STOPPED -> RawUsageEventType.ACTIVITY_STOPPED
                EVENT_SCREEN_INTERACTIVE -> RawUsageEventType.SCREEN_ON
                EVENT_SCREEN_NON_INTERACTIVE,
                EVENT_KEYGUARD_SHOWN,
                EVENT_DEVICE_SHUTDOWN,
                -> RawUsageEventType.SCREEN_OFF
                else -> null
            } ?: continue

            result.add(
                RawUsageEvent(
                    packageName = cursor.packageName.orEmpty(),
                    className = cursor.className,
                    type = mappedType,
                    timestampMs = cursor.timeStamp,
                ),
            )
        }
        return result
    }

    private fun fallbackAppName(packageName: String): String {
        val last = packageName.substringAfterLast('.')
        return last.replaceFirstChar { it.uppercase() }.ifEmpty { packageName }
    }
}
