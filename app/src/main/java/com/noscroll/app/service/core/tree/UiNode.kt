package com.noscroll.app.service.core.tree

/**
 * Ekran koordinat sınırlarını Android Rect bağımlılığı olmadan temsil eden saf veri sınıfı.
 */
data class UiBounds(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top

    fun isOnScreen(screenWidth: Int, screenHeight: Int): Boolean {
        if (screenWidth <= 0 || screenHeight <= 0) return true
        return width > 0 &&
                height > 0 &&
                right > 0 &&
                bottom > 0 &&
                left < screenWidth &&
                top < screenHeight
    }

    companion object {
        val EMPTY = UiBounds(0, 0, 0, 0)
    }
}

/**
 * Android AccessibilityNodeInfo için saf-Kotlin soyutlama arayüzü.
 * Dedektörlerin gerçek cihaz olmadan JUnit ile birebir test edilebilmesini sağlar.
 */
interface UiNode {
    val viewId: String
    val className: String
    val text: String
    val contentDescription: String
    val packageName: String
    val isVisibleToUser: Boolean
    val isSelected: Boolean
    val isFocused: Boolean
    val isAccessibilityFocused: Boolean
    val isClickable: Boolean
    val isPassword: Boolean
    val childCount: Int
    val bounds: UiBounds

    fun getChild(index: Int): UiNode?
    fun getParent(): UiNode?
    fun findByViewId(fullViewId: String): List<UiNode>
    fun findByText(query: String): List<UiNode>
    fun retainCopy(): UiNode
    fun performClick(): Boolean
    fun recycle()
}
