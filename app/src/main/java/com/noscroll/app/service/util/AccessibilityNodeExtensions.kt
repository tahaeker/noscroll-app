package com.noscroll.app.service.util

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * AccessibilityNodeInfo nesneleri ile güvenli işlem yapıp derhal recycle eden extension fonksiyon.
 */
@Suppress("DEPRECATION")
inline fun <T> AccessibilityNodeInfo.useAndRecycle(block: (AccessibilityNodeInfo) -> T): T {
    return try {
        block(this)
    } finally {
        this.recycle()
    }
}

/**
 * Verilen düğümün en üst atasına (root) kadar çıkar ve ara düğümleri derhal recycle eder.
 */
@Suppress("DEPRECATION")
fun AccessibilityNodeInfo.getTopAncestor(): AccessibilityNodeInfo {
    var current = this
    while (true) {
        val parent = current.parent ?: break
        current.recycle()
        current = parent
    }
    return current
}

/**
 * Belirli bir hedef paket için hiyerarşide yukarı çıkar.
 * Eğer ebeveyn düğümün paket adı hedef paketten farklılaşırsa (sistem penceresi, MIUI launcher vb.),
 * yabancı ebeveyne geçmeyip hedef pakete ait en üst düğümde durur.
 */
@Suppress("DEPRECATION")
fun AccessibilityNodeInfo.getTopAncestorForPackage(targetPackage: String): AccessibilityNodeInfo {
    var current = this
    while (true) {
        val parent = current.parent ?: break
        val parentPkg = parent.packageName?.toString() ?: ""
        if (targetPackage.isNotEmpty() && parentPkg.isNotEmpty() && parentPkg != targetPackage) {
            parent.recycle()
            break
        }
        current.recycle()
        current = parent
    }
    return current
}

/**
 * Tıklanabilir (clickable) düğümü arar. Düğümün kendisi tıklanabilir değilse
 * hiyerarşide yukarı doğru tıklanabilir üst ebeveyni arar ve ara düğümleri recycle eder.
 */
@Suppress("DEPRECATION")
fun AccessibilityNodeInfo.resolveClickableTarget(): AccessibilityNodeInfo? {
    if (this.isClickable) {
        return this
    }

    var currentParent = this.parent
    while (currentParent != null) {
        if (currentParent.isClickable) {
            return currentParent
        }
        val nextParent = currentParent.parent
        currentParent.recycle()
        currentParent = nextParent
    }

    return null
}

/**
 * İlgili paket adına ait tüm kök düğümleri (rootInActiveWindow, event.source, windows)
 * toleranslı, güvenli ve tekrarsız bir şekilde toplar.
 *
 * event.source doğrudan hedef uygulamaya aitse, getTopAncestorForPackage ile paket adı bozulmadan
 * en üst geçerli düğüm yakalanır. Kök düğüm kaybolursa doğrudan event.source taranmak üzere eklenir.
 */
@Suppress("DEPRECATION")
fun AccessibilityService.collectRootNodes(
    event: AccessibilityEvent,
    isTargetPackage: (String) -> Boolean,
): List<AccessibilityNodeInfo> {
    val rootNodesToScan = mutableListOf<AccessibilityNodeInfo>()

    // Kaynak 1: rootInActiveWindow (Eğer hedef pakete aitse)
    val activeRoot = rootInActiveWindow
    if (activeRoot != null) {
        val pkg = activeRoot.packageName?.toString() ?: ""
        if (isTargetPackage(pkg)) {
            rootNodesToScan.add(activeRoot)
        } else {
            activeRoot.recycle()
        }
    }

    // Kaynak 2: event.source üzerinden hedef paketin en üst atasına ulaş
    val sourceNode = event.source
    if (sourceNode != null) {
        val sourcePkg = sourceNode.packageName?.toString() ?: ""
        if (isTargetPackage(sourcePkg)) {
            val topParent = sourceNode.getTopAncestorForPackage(sourcePkg)
            val pkg = topParent.packageName?.toString() ?: ""
            if (isTargetPackage(pkg)) {
                if (rootNodesToScan.none { it == topParent }) {
                    rootNodesToScan.add(topParent)
                } else {
                    topParent.recycle()
                }
            } else {
                // Paket adı bozulduysa doğrudan event.source'u fallback olarak ekle
                topParent.recycle()
                val freshSource = event.source
                if (freshSource != null) {
                    if (rootNodesToScan.none { it == freshSource }) {
                        rootNodesToScan.add(freshSource)
                    } else {
                        freshSource.recycle()
                    }
                }
            }
        } else {
            val topParent = sourceNode.getTopAncestor()
            val pkg = topParent.packageName?.toString() ?: ""
            if (isTargetPackage(pkg)) {
                if (rootNodesToScan.none { it == topParent }) {
                    rootNodesToScan.add(topParent)
                } else {
                    topParent.recycle()
                }
            } else {
                topParent.recycle()
            }
        }
    }

    // Kaynak 3: getWindows() üzerinden ilgili pakete ait uygulama pencereleri
    val windowList = windows
    if (!windowList.isNullOrEmpty()) {
        for (window in windowList) {
            if (window.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                val root = window.root
                if (root != null) {
                    val pkg = root.packageName?.toString() ?: ""
                    if (isTargetPackage(pkg) && rootNodesToScan.none { it == root }) {
                        rootNodesToScan.add(root)
                    } else {
                        root.recycle()
                    }
                }
            }
        }
    }

    return rootNodesToScan
}
