package dev.flondy.snapchronik.core

import dev.flondy.snapchronik.data.MItem

data class FolderNode(val path: String, val name: String, val itemCount: Int, val children: List<FolderNode>)
data class FolderEntry(val node: FolderNode, val depth: Int)

/** Path helpers shared by folder exclusion, browsing and tests. */
object FolderPaths {
    private class MutableFolder(val path: String, val name: String) {
        var itemCount = 0
        val children = linkedMapOf<String, MutableFolder>()
    }

    fun normalize(path: String): String = path.replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." }.joinToString("/")

    fun directoryOf(rel: String): String = normalize(rel).substringBeforeLast('/', "")

    fun contains(rel: String, folder: String): Boolean {
        val target = normalize(folder)
        if (target.isEmpty()) return true
        val directory = directoryOf(rel)
        return directory == target || directory.startsWith("$target/")
    }

    fun isExcluded(rel: String, excludedFolders: Set<String>): Boolean =
        excludedFolders.any { it.isNotBlank() && contains(rel, it) }

    fun tree(items: List<MItem>): List<FolderNode> {
        val root = MutableFolder("", "")
        items.forEach { item ->
            var parent = root
            var path = ""
            directoryOf(item.rel).split('/').filter { it.isNotBlank() }.forEach { name ->
                path = if (path.isEmpty()) name else "$path/$name"
                parent = parent.children.getOrPut(path) { MutableFolder(path, name) }
                parent.itemCount++
            }
        }
        fun freeze(folder: MutableFolder): FolderNode = FolderNode(
            folder.path,
            folder.name,
            folder.itemCount,
            folder.children.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }).map(::freeze),
        )
        return root.children.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }).map(::freeze)
    }

    fun visible(tree: List<FolderNode>, expanded: Set<String>): List<FolderEntry> {
        val result = mutableListOf<FolderEntry>()
        fun append(nodes: List<FolderNode>, depth: Int) {
            nodes.forEach { node ->
                result += FolderEntry(node, depth)
                if (node.path in expanded) append(node.children, depth + 1)
            }
        }
        append(tree, 0)
        return result
    }
}
