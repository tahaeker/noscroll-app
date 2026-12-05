package com.noscroll.app.service.diagnostics

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.noscroll.app.BuildConfig
import java.util.ArrayDeque

/**
 * Yalnızca DEBUG derlemelerinde aktif olan gizlilik korumalı tanı kaydedicisi.
 * Release APK'da tüm metodlar anında return eder: sıfır BFS, sıfır GC baskısı, sıfır Logcat çıktısı.
 */
object DiagnosticsRecorder {

    const val TAG = "NoScrollDiag"

    private const val MAX_DIAG_NODES = 120
    private const val MAX_DIAG_DEPTH = 12
    private const val MIN_DUMP_INTERVAL_MS = 1500L

    private var lastDumpTimestamp: Long = 0L
    private var lastDumpPackage: String = ""

    private val STRUCTURAL_KEYWORDS = listOf(
        "reel", "reels", "shorts", "story", "stories", "makaralar",
        "clips", "home", "ana sayfa", "feed", "akış", "explore", "keşfet",
        "search", "ara", "remix", "remiks", "ses", "audio", "sound",
        "back", "geri", "kapat", "close", "mesaj", "message"
    )

    fun onEventReceived(
        event: AccessibilityEvent,
        targetPackage: String,
        service: AccessibilityService,
    ) {
        if (!BuildConfig.DEBUG) return

        val eventType = event.eventType
        val eventTypeStr = eventTypeToString(eventType)
        val eventPkg = event.packageName?.toString() ?: ""

        if (targetPackage.isEmpty()) return

        val windowSummary = getWindowsSummary(service, event.windowId)
        Log.d(
            TAG,
            "[EVENT] type=$eventTypeStr pkg=$eventPkg target=$targetPackage | $windowSummary"
        )

        val currentTime = SystemClock.uptimeMillis()
        val isPriorityTrigger = eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED

        val isTimeElapsed = (currentTime - lastDumpTimestamp) >= MIN_DUMP_INTERVAL_MS
        val isPackageChanged = targetPackage != lastDumpPackage

        if (isPriorityTrigger || isTimeElapsed || isPackageChanged) {
            lastDumpTimestamp = currentTime
            lastDumpPackage = targetPackage
            captureAndDumpHierarchy(service, event, targetPackage, eventTypeStr)
        }
    }

    fun onDebounced(targetPackage: String, state: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, "[DEBOUNCED] pkg=$targetPackage state=$state")
    }

    fun onPlatformDisabled(platformId: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, "[PLATFORM_DISABLED] platformId=$platformId")
    }

    fun onActionEvaluated(
        targetPackage: String,
        detectorId: String,
        shortDetected: Boolean,
        actionExecuted: Boolean,
        metricIncremented: Boolean,
        durationMs: Long,
    ) {
        if (!BuildConfig.DEBUG) return
        if (actionExecuted) {
            Log.i(
                TAG,
                "[ACTION_EXECUTED] pkg=$targetPackage detector=$detectorId metricInc=$metricIncremented latency=${durationMs}ms"
            )
        } else {
            Log.d(
                TAG,
                "[EVAL] pkg=$targetPackage detector=$detectorId detected=$shortDetected latency=${durationMs}ms"
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun captureAndDumpHierarchy(
        service: AccessibilityService,
        event: AccessibilityEvent,
        targetPackage: String,
        triggerEventStr: String,
    ) {
        var rootToDump: AccessibilityNodeInfo? = null
        try {
            val activeRoot = service.rootInActiveWindow
            if (activeRoot != null) {
                if (activeRoot.packageName?.toString() == targetPackage) {
                    rootToDump = activeRoot
                } else {
                    activeRoot.recycle()
                }
            }

            if (rootToDump == null) {
                val src = event.source
                if (src != null) {
                    if (src.packageName?.toString() == targetPackage) {
                        rootToDump = src
                    } else {
                        src.recycle()
                    }
                }
            }

            if (rootToDump != null) {
                dumpHierarchy(rootToDump, targetPackage, triggerEventStr)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hiyerarşi dökümünde hata: ${e.message}")
        } finally {
            rootToDump?.recycle()
        }
    }

    @Suppress("DEPRECATION")
    private fun dumpHierarchy(
        rootNode: AccessibilityNodeInfo,
        targetPackage: String,
        triggerEventStr: String,
    ) {
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(Pair(AccessibilityNodeInfo.obtain(rootNode), 0))

        var scannedNodes = 0
        var loggedNodes = 0
        val startTime = SystemClock.uptimeMillis()
        val reusableRect = Rect()

        Log.d(TAG, "--- [TREE_START] pkg=$targetPackage trigger=$triggerEventStr ---")

        try {
            while (queue.isNotEmpty() && scannedNodes < MAX_DIAG_NODES) {
                val (current, depth) = queue.removeFirst()
                scannedNodes++

                val viewId = current.viewIdResourceName ?: ""
                val simpleClass = (current.className?.toString() ?: "").substringAfterLast('.')
                val isClickable = current.isClickable
                val isSelected = current.isSelected
                val isVisible = current.isVisibleToUser
                current.getBoundsInScreen(reusableRect)

                val textMasked = maskTextAndFindKeywords(current.text)
                val descMasked = maskTextAndFindKeywords(current.contentDescription)

                val isSignificant = viewId.isNotEmpty() ||
                        isClickable || isSelected ||
                        depth <= 1 ||
                        simpleClass.contains("Pager", ignoreCase = true) ||
                        simpleClass.contains("Recycler", ignoreCase = true) ||
                        simpleClass.contains("Player", ignoreCase = true)

                if (isSignificant) {
                    loggedNodes++
                    Log.d(
                        TAG,
                        "  d=$depth | $simpleClass | id=$viewId | vis=${if (isVisible) "T" else "F"} | clk=${if (isClickable) "T" else "F"} | sel=${if (isSelected) "T" else "F"} | b=${reusableRect.toShortString()} | txt=($textMasked) | desc=($descMasked)"
                    )
                }

                if (depth < MAX_DIAG_DEPTH && scannedNodes < MAX_DIAG_NODES) {
                    val childCount = current.childCount
                    for (i in 0 until childCount) {
                        val child = try { current.getChild(i) } catch (_: Exception) { null }
                        if (child != null) {
                            queue.add(Pair(child, depth + 1))
                        }
                    }
                }

                current.recycle()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Düğüm ağacı taranırken hata: ${e.message}")
        } finally {
            while (queue.isNotEmpty()) {
                try { queue.removeFirst().first.recycle() } catch (_: Exception) { }
            }
        }

        val elapsedMs = SystemClock.uptimeMillis() - startTime
        Log.d(
            TAG,
            "--- [TREE_END] pkg=$targetPackage scanned=$scannedNodes logged=$loggedNodes timeMs=${elapsedMs}ms ---"
        )
    }

    private fun maskTextAndFindKeywords(cs: CharSequence?): String {
        if (cs == null || cs.isEmpty()) return "len=0"
        val str = cs.toString()
        val lower = str.lowercase()
        val matchedKw = STRUCTURAL_KEYWORDS.filter { lower.contains(it) }
        return if (matchedKw.isNotEmpty()) {
            "len=${str.length},kw=[${matchedKw.joinToString(",")}]"
        } else {
            "len=${str.length}"
        }
    }

    @Suppress("DEPRECATION")
    private fun getWindowsSummary(service: AccessibilityService, eventWindowId: Int): String {
        val windowList = try { service.windows } catch (_: Exception) { null }
        if (windowList.isNullOrEmpty()) return "eventWinId=$eventWindowId"

        val sb = StringBuilder("eventWinId=").append(eventWindowId).append(" | windows=[")
        for (i in windowList.indices) {
            val w = windowList[i]
            val typeStr = when (w.type) {
                AccessibilityWindowInfo.TYPE_APPLICATION -> "APP"
                AccessibilityWindowInfo.TYPE_SYSTEM -> "SYS"
                AccessibilityWindowInfo.TYPE_INPUT_METHOD -> "IME"
                else -> "W_${w.type}"
            }
            sb.append("{id=").append(w.id)
                .append(",type=").append(typeStr)
                .append(",foc=").append(w.isFocused)
            val rootNode = try { w.root } catch (_: Exception) { null }
            if (rootNode != null) {
                sb.append(",pkg=").append(rootNode.packageName ?: "?")
                rootNode.recycle()
            }
            sb.append("}")
            if (i < windowList.lastIndex) sb.append(",")
        }
        sb.append("]")
        return sb.toString()
    }

    private fun eventTypeToString(eventType: Int): String {
        return when (eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> "WINDOW_CONTENT"
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> "VIEW_SCROLLED"
            AccessibilityEvent.TYPE_VIEW_SELECTED -> "VIEW_SELECTED"
            AccessibilityEvent.TYPE_VIEW_CLICKED -> "VIEW_CLICKED"
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> "WINDOWS_CHANGED"
            else -> AccessibilityEvent.eventTypeToString(eventType)
        }
    }
}
