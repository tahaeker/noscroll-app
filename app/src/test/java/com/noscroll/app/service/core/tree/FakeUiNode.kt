package com.noscroll.app.service.core.tree

/**
 * Birim testleri için saf-Kotlin sahte UiNode ağacı.
 */
class FakeUiNode(
    override val viewId: String = "",
    override val className: String = "android.view.View",
    override val text: String = "",
    override val contentDescription: String = "",
    override val packageName: String = "",
    override val isVisibleToUser: Boolean = true,
    override val isSelected: Boolean = false,
    override val isFocused: Boolean = false,
    override val isAccessibilityFocused: Boolean = false,
    override val isClickable: Boolean = false,
    override val isPassword: Boolean = false,
    override val bounds: UiBounds = UiBounds(0, 0, 1080, 2400),
    val children: List<FakeUiNode> = emptyList(),
) : UiNode {

    private var parentNode: FakeUiNode? = null
    var clicked: Boolean = false
        private set

    init {
        for (child in children) {
            child.parentNode = this
        }
    }

    override val childCount: Int get() = children.size

    override fun getChild(index: Int): UiNode? = children.getOrNull(index)

    override fun getParent(): UiNode? = parentNode

    override fun findByViewId(fullViewId: String): List<UiNode> {
        val result = mutableListOf<UiNode>()
        collectMatches(result) { it.viewId == fullViewId }
        return result
    }

    override fun findByText(query: String): List<UiNode> {
        val lower = query.lowercase()
        val result = mutableListOf<UiNode>()
        collectMatches(result) {
            it.text.lowercase().contains(lower) || it.contentDescription.lowercase().contains(lower)
        }
        return result
    }

    private fun collectMatches(out: MutableList<UiNode>, predicate: (FakeUiNode) -> Boolean) {
        if (predicate(this)) out.add(this)
        for (child in children) {
            child.collectMatches(out, predicate)
        }
    }

    override fun retainCopy(): UiNode = this

    override fun performClick(): Boolean {
        clicked = true
        return true
    }

    override fun recycle() {
        // Test double no-op
    }
}
