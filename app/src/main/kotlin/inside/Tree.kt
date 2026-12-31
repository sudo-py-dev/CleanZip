package com.cleanzip.app.inside

import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Entry
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.Natural
import com.cleanzip.app.files.Wanted

/** A file or folder inside an archive. [files] are the numbers of all files in it, from low to high. */
class Node(
    val name: String,
    val path: String,
    val children: List<Node>,
    val files: IntArray,
    val size: Long,
    val isFolder: Boolean,
) {
    val kind = if (isFolder) Kind.FOLDER else Kind.of(name)

    /** How much of it is out when the work has [reached] this number. The files come out in that order. */
    fun partDone(reached: Int): Float {
        if (files.isEmpty()) return 1f
        val at = files.binarySearch(reached)
        return (if (at >= 0) at else -at - 1) / files.size.toFloat()
    }
}

/** An archive is only a long list. People think in folders, and some archives do not even name them. */
object Tree {
    private const val DEEPEST = 60 // why: a made-up archive with thousands of levels would end the app

    fun of(contents: Contents): Node =
        build(
            "",
            "",
            contents.entries
                .map {
                    it to steps(it)
                }.filter { it.second.isNotEmpty() },
        )

    private fun steps(entry: Entry): List<String> {
        val steps = entry.path.split('/', '\\').filter { it.isNotEmpty() && it != "." }
        return if (steps.size <= DEEPEST) steps else steps.take(DEEPEST) + steps.drop(DEEPEST).joinToString("/")
    }

    private fun build(
        name: String,
        path: String,
        inside: List<Pair<Entry, List<String>>>,
    ): Node {
        val children =
            inside
                .groupBy { it.second.first() }
                .flatMap { (step, all) -> below(step, if (path.isEmpty()) step else "$path/$step", all) }
                .sortedWith(compareBy<Node> { !it.isFolder }.then(compareBy(Natural) { it.name }))
        val files = children.flatMap { it.files.asList() }.toIntArray().also { it.sort() }
        return Node(name, path, children, files, children.sumOf { it.size }, isFolder = true)
    }

    /** One archive can have two files with one name, and a file and a folder with one name. */
    private fun below(
        step: String,
        path: String,
        all: List<Pair<Entry, List<String>>>,
    ): List<Node> {
        val (here, deeper) = all.partition { it.second.size == 1 && !it.first.isFolder }
        val files =
            here.map { (entry, _) ->
                Node(step, path, emptyList(), intArrayOf(entry.index), entry.size ?: 0, isFolder = false)
            }
        if (deeper.isEmpty()) return files
        return files + build(step, path, deeper.map { it.first to it.second.drop(1) }.filter { it.second.isNotEmpty() })
    }

    /** Most archives hold one folder and nothing beside it. What is in there is what a person looks for. */
    fun startOf(root: Node): Node =
        root.children.singleOrNull()?.takeIf { it.isFolder && it.children.isNotEmpty() } ?: root

    /** Every file and folder below [node] with such a name. */
    fun search(
        node: Node,
        wanted: Wanted,
    ): Sequence<Node> =
        node.children.asSequence().flatMap { child ->
            sequenceOf(child).filter { wanted.fits(it.name) } + search(child, wanted)
        }

    /** The file with this number. */
    fun fileWith(
        node: Node,
        index: Int,
    ): Node? =
        if (node.isFolder) {
            node.children.find { it.files.binarySearch(index) >= 0 }?.let { fileWith(it, index) }
        } else {
            node
        }

    fun find(
        root: Node,
        path: String,
    ): Node? =
        generateSequence(root) { node -> node.children.find { it.isFolder && path.isIn(it.path) } }.find {
            it.path ==
                path
        }

    private fun String.isIn(folder: String) = this == folder || startsWith("$folder/")
}
