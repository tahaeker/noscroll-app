package com.noscroll.app.service.core.tree

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.noscroll.app.service.util.resolveClickableTarget

/**
 * Android AccessibilityNodeInfo nesnesini saf UiNode arayüzüne saran adaptör.
 * Tüm node erişimleri ve recycle() çağrıları hata-toleranslı olarak sarmalanmıştır.
 */
@Suppress("DEPRECATION")
class AndroidUiNode(
    private val raw: AccessibilityNodeInfo,
) : UiNode {

    override val viewId: String
        get() = try { raw.viewIdResourceName ?: "" } catch (_: Exception) { "" }

    override val className: String
        get() = try { raw.className?.toString() ?: "" } catch (_: Exception) { "" }

    override val isPassword: Boolean
        get() = try { raw.isPassword } catch (_: Exception) { false }

    override val text: String
        get() = if (isPassword) "" else try { raw.text?.toString() ?: "" } catch (_: Exception) { "" }

    override val contentDescription: String
        get() = if (isPassword) "" else try { raw.contentDescription?.toString() ?: "" } catch (_: Exception) { "" }

    override val packageName: String
        get() = try { raw.packageName?.toString() ?: "" } catch (_: Exception) { "" }

    override val isVisibleToUser: Boolean
        get() = try { raw.isVisibleToUser } catch (_: Exception) { false }

    override val isSelected: Boolean
        get() = try { raw.isSelected } catch (_: Exception) { false }

    override val isFocused: Boolean
        get() = try { raw.isFocused } catch (_: Exception) { false }

    override val isAccessibilityFocused: Boolean
        get() = try { raw.isAccessibilityFocused } catch (_: Exception) { false }

    override val isClickable: Boolean
        get() = try { raw.isClickable } catch (_: Exception) { false }

    override val childCount: Int
        get() = try { raw.childCount } catch (_: Exception) { 0 }

    private var cachedBounds: UiBounds? = null

    override val bounds: UiBounds
        get() {
            cachedBounds?.let { return it }
            val rect = Rect()
            return try {
                raw.getBoundsInScreen(rect)
                UiBounds(rect.left, rect.top, rect.right, rect.bottom).also { cachedBounds = it }
            } catch (_: Exception) {
                UiBounds.EMPTY
            }
        }

    override fun getChild(index: Int): UiNode? {
        return try {
            raw.getChild(index)?.let { AndroidUiNode(it) }
        } catch (_: Exception) {
            null
        }
    }

    override fun getParent(): UiNode? {
        return try {
            raw.parent?.let { AndroidUiNode(it) }
        } catch (_: Exception) {
            null
        }
    }

    override fun findByViewId(fullViewId: String): List<UiNode> {
        return try {
            raw.findAccessibilityNodeInfosByViewId(fullViewId)?.map { AndroidUiNode(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun findByText(query: String): List<UiNode> {
        return try {
            raw.findAccessibilityNodeInfosByText(query)?.map { AndroidUiNode(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun retainCopy(): UiNode {
        return AndroidUiNode(AccessibilityNodeInfo.obtain(raw))
    }

    override fun performClick(): Boolean {
        return try {
            val clickable = raw.resolveClickableTarget() ?: return false
            val result = clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (clickable !== raw) {
                try { clickable.recycle() } catch (_: Exception) { }
            }
            result
        } catch (_: Exception) {
            false
        }
    }

    override fun recycle() {
        try {
            raw.recycle()
        } catch (_: Exception) {
            // Çift recycle veya API 33+ durumlarında sessizce geç
        }
    }
}
