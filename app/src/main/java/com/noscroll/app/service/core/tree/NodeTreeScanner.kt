package com.noscroll.app.service.core.tree

import java.util.ArrayDeque

/**
 * Tüm platform dedektörlerinin paylaştığı tek, sızıntısız ve gerçek budamalı (Sub-tree Pruning)
 * Breadth-First Search (BFS) UI ağacı tarayıcısı.
 */
object NodeTreeScanner {

    private data class QueueItem(
        val node: UiNode,
        val depth: Int,
    )

    /**
     * Verilen kök düğümü sınırlandırılmış BFS ile tarar.
     *
     * @param root Taranacak kök düğüm (tarayıcı kendi kopyasını alır, caller'ın kökünü recycle etmez)
     * @param maxDepth Maksimum derinlik
     * @param maxNodes Maksimum taranacak düğüm sayısı
     * @param screenWidth Ekran genişliği (görünürlük budaması için)
     * @param screenHeight Ekran yüksekliği (görünürlük budaması için)
     * @param pruneInvisible true ise depth >= 3 ve ekran dışı görünmeyen alt ağaçlar gerçekten budanır
     * @param visitor Her düğüm için çağrılır; false döndürürse tarama erken sonlandırılır
     */
    fun scanBfs(
        root: UiNode,
        maxDepth: Int,
        maxNodes: Int,
        screenWidth: Int,
        screenHeight: Int,
        pruneInvisible: Boolean = true,
        visitor: (node: UiNode, depth: Int, isVisible: Boolean) -> Boolean,
    ) {
        val queue = ArrayDeque<QueueItem>()
        queue.add(QueueItem(root.retainCopy(), 0))

        var scanned = 0
        try {
            while (queue.isNotEmpty() && scanned < maxNodes) {
                val item = queue.removeFirst()
                val current = item.node
                val depth = item.depth
                scanned++

                val isVisible = current.isVisibleToUser ||
                        current.bounds.isOnScreen(screenWidth, screenHeight)

                val shouldContinue = if (!pruneInvisible || depth < 3 || isVisible) {
                    visitor(current, depth, isVisible)
                } else {
                    true
                }

                if (!shouldContinue) {
                    current.recycle()
                    break
                }

                // Gerçek Alt Ağaç Budama: Kök katmanlar (depth < 3) veya ekranda görünür düğümlerin çocuklarını tara.
                val shouldDescend = !pruneInvisible || depth < 3 || isVisible
                if (shouldDescend && depth < maxDepth && scanned < maxNodes) {
                    val count = current.childCount
                    for (i in 0 until count) {
                        val child = current.getChild(i)
                        if (child != null) {
                            queue.add(QueueItem(child, depth + 1))
                        }
                    }
                }

                current.recycle()
            }
        } finally {
            while (queue.isNotEmpty()) {
                queue.removeFirst().node.recycle()
            }
        }
    }

    /**
     * Düğümün veya üst ebeveynlerinin (maxParentDepth katmana kadar) isSelected durumunu sızıntısız kontrol eder.
     */
    fun isNodeOrAncestorSelected(node: UiNode, maxParentDepth: Int = 3): Boolean {
        if (node.isSelected) return true

        var currentParent = node.getParent()
        var depth = 0
        while (currentParent != null && depth < maxParentDepth) {
            val selected = currentParent.isSelected
            val nextParent = currentParent.getParent()
            currentParent.recycle()
            if (selected) {
                nextParent?.recycle()
                return true
            }
            currentParent = nextParent
            depth++
        }
        currentParent?.recycle()
        return false
    }

    /**
     * Doğrudan View ID listesini O(1) sorgular ve tüm dönen düğümleri derhal recycle eder.
     */
    fun hasAnyViewId(root: UiNode, fullViewIds: List<String>): Boolean {
        for (id in fullViewIds) {
            val nodes = root.findByViewId(id)
            if (nodes.isNotEmpty()) {
                for (n in nodes) n.recycle()
                return true
            }
        }
        return false
    }

    /**
     * Doğrudan metin listesini sorgular; dönen düğümlerde koşul sağlanıyorsa true döner ve hepsini recycle eder.
     */
    fun hasAnyMatchingText(
        root: UiNode,
        queries: List<String>,
        predicate: (UiNode) -> Boolean = { true },
    ): Boolean {
        for (q in queries) {
            val nodes = root.findByText(q)
            if (nodes.isNotEmpty()) {
                var matched = false
                try {
                    for (n in nodes) {
                        if (predicate(n)) {
                            matched = true
                            break
                        }
                    }
                } finally {
                    for (n in nodes) n.recycle()
                }
                if (matched) return true
            }
        }
        return false
    }
}
