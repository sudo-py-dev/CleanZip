package com.cleanfolder.app.files

import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.PriorityQueue

/** Only what a person knows is for the main screen. Apps keep their own things in the other folders. */
private fun Path.isForPeople(storage: Path) =
    this == storage || !(fileName.toString().startsWith('.') || (parent?.fileName?.toString() == ANDROID && isOfApps()))

private fun Path.isOfApps() = fileName.toString() in closed

private const val ANDROID = "Android"
private val closed = setOf("data", "obb")
private val newestLast = compareBy<Item> { it.time }

/** The newest of all that come. */
private class Newest(
    private val most: Int,
) {
    private val found = PriorityQueue(newestLast)

    fun add(item: Item) {
        found += item
        if (found.size > most) found.poll()
    }

    fun all(): List<Item> = found.sortedWith(newestLast.reversed())
}

/** What the main screen shows of one storage. */
data class Sight(
    val sizes: Map<Group, Long> = emptyMap(),
    val downloads: Long = 0,
    val recent: List<Item> = emptyList(),
) {
    /** Of the phone and its card together. */
    operator fun plus(other: Sight) =
        Sight(
            (sizes.keys + other.sizes.keys).associateWith { (sizes[it] ?: 0) + (other.sizes[it] ?: 0) },
            downloads + other.downloads,
            (recent + other.recent).sortedWith(newestLast.reversed()).take(MOST),
        )

    companion object {
        const val MOST = 20
    }
}

/** Gathers it on the way through all folders of a [storage]. */
internal class Seen(
    private val storage: Path,
) {
    private val sizes = LongArray(Group.entries.size)
    private val newest = Newest(Sight.MOST)
    private val download = storage.resolve("Download")
    private var downloads = 0L // why: it counts
    private var hidden: Path? = null // why: all below this folder is left out

    fun enter(folder: Path) {
        if (hidden == null && !folder.isForPeople(storage)) hidden = folder
    }

    fun leave(folder: Path) {
        if (hidden == folder) hidden = null
    }

    fun file(
        item: Item,
        kind: Stuffing,
    ) {
        val name = item.file.name
        if (hidden != null || name.startsWith('.')) return
        val size = item.amount ?: 0
        Group.of(kind)?.let { sizes[it.ordinal] += size }
        if (item.file.toPath().startsWith(download)) downloads += size
        if (Group.RECENT.holds(name) && size > 0) newest.add(item)
    }

    fun sight() = Sight(Group.entries.associateWith { sizes[it.ordinal] } - Group.RECENT, downloads, newest.all())
}

/** All files of a [group], the newest first. Null when it was stopped. */
fun Folders.gather(
    group: Group,
    isStopped: () -> Boolean = { false },
): List<Item>? {
    val found = Newest(if (group == Group.RECENT) MANY else Int.MAX_VALUE)
    storages().forEach { storage ->
        val top = storage.toPath()
        val walk =
            object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(
                    path: Path,
                    facts: BasicFileAttributes,
                ) = if (path.isForPeople(top)) FileVisitResult.CONTINUE else FileVisitResult.SKIP_SUBTREE

                override fun visitFile(
                    path: Path,
                    facts: BasicFileAttributes,
                ): FileVisitResult {
                    if (isStopped()) return FileVisitResult.TERMINATE
                    val name = path.fileName.toString()
                    if (facts.isRegularFile && !name.startsWith('.') && group.holds(name)) {
                        val file = path.toFile()
                        found.add(Item(file, Kind.of(file), facts.size(), facts.lastModifiedTime().toMillis()))
                    }
                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(
                    path: Path,
                    problem: IOException,
                ) = FileVisitResult.CONTINUE

                override fun postVisitDirectory(
                    path: Path,
                    problem: IOException?,
                ) = FileVisitResult.CONTINUE
            }
        Files.walkFileTree(top, walk)
    }
    return if (isStopped()) null else found.all()
}

private const val MANY = 200
