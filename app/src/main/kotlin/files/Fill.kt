package com.cleanfolder.app.files

import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.engine.Safe
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.PriorityQueue

/** The files of one storage, counted. */
data class Fill(
    val storage: File,
    /** Null when Android does not say it. */
    val space: Space?,
    val files: Int = 0,
    val sums: Map<Stuffing, Long> = emptyMap(),
    /** The biggest of each kind, the biggest first. */
    val biggest: Map<Stuffing, List<Item>> = emptyMap(),
    /** All from [HUGE] on. */
    val huge: List<Item> = emptyList(),
    /** What was deleted and still waits. */
    val bin: Long = 0,
    /** Of the same size, so they can be the same. */
    val alike: List<List<Item>> = emptyList(),
    /** What can go. Known at the end. */
    val spare: Map<Spare, List<Item>> = emptyMap(),
    /** For the main screen. Known at the end. */
    val sight: Sight = Sight(),
    val isDone: Boolean = false,
) {
    /** What no app is shown: the apps, their data, and Android. Known at the end. */
    val hidden get() = if (isDone && space != null) (space.used - sums.values.sum() - bin).coerceAtLeast(0) else 0

    /** Without what is not there any more. The sums stay until it is counted again. */
    fun present() =
        copy(
            biggest = biggest.mapValues { (_, items) -> items.filter { it.file.exists() } },
            huge = huge.filter { it.file.exists() },
            spare = spare.mapValues { (_, items) -> items.filter { it.file.exists() } },
        )

    companion object {
        const val HUGE = 500_000_000L

        /** So many of each kind are in the list. */
        const val MOST = 50

        /** Smaller ones free nothing worth a look. */
        const val WORTH = 100_000L
    }
}

/** Looks into every folder, hidden ones too, because they take space as well. Null when it was stopped. */
fun fillOf(
    storage: File,
    isStopped: () -> Boolean,
    onStep: (Fill) -> Unit = {},
): Fill? {
    val counter = Counter(storage, isStopped, onStep)
    Files.walkFileTree(storage.toPath(), counter)
    return if (isStopped()) null else counter.fill(isDone = true)
}

private class Counter(
    private val storage: File,
    private val isStopped: () -> Boolean,
    private val onStep: (Fill) -> Unit,
) : SimpleFileVisitor<Path>() {
    private val space = spaceOf(storage)
    private val inBin = storage.resolve(Bin.FOLDER).toPath()
    private val inSafe = storage.resolve(Safe.FOLDER).toPath()
    private val sums = LongArray(Stuffing.entries.size)
    private val biggest = Stuffing.entries.map { PriorityQueue<Item>(compareBy { it.amount }) }
    private val huge = ArrayList<Item>()
    private val bySize = HashMap<Long, MutableList<Item>>()
    private val spare = SpareFinder(storage, System.currentTimeMillis())
    private val seen = Seen(storage.toPath())
    private var files = 0 // why: it counts
    private var bin = 0L // why: the same

    override fun preVisitDirectory(
        path: Path,
        facts: BasicFileAttributes,
    ): FileVisitResult {
        spare.enter(path, facts.lastModifiedTime().toMillis())
        seen.enter(path)
        return FileVisitResult.CONTINUE
    }

    override fun visitFile(
        path: Path,
        facts: BasicFileAttributes,
    ): FileVisitResult {
        if (isStopped()) return FileVisitResult.TERMINATE
        val isOwn = path.startsWith(inBin) || path.startsWith(inSafe)
        if (facts.isRegularFile && !isOwn) count(path, facts) else spare.touch()
        // It takes space, but no list shows what is in there, or somebody deletes it
        if (path.startsWith(inSafe)) sums[Stuffing.OTHERS.ordinal] += facts.size()
        if (facts.isRegularFile && path.startsWith(inBin)) bin += facts.size()
        return FileVisitResult.CONTINUE
    }

    private fun count(
        path: Path,
        facts: BasicFileAttributes,
    ) {
        val name = path.fileName.toString()
        val kind = Stuffing.of(name)
        val size = facts.size()
        files++
        sums[kind.ordinal] += size
        val file = path.toFile()
        val item = Item(file, Kind.of(name), size, facts.lastModifiedTime().toMillis())
        spare.file(item)
        seen.file(item, kind)
        val best = biggest[kind.ordinal]
        val isBig = best.size < Fill.MOST || size > (best.peek()?.amount ?: 0)
        if (isBig || size >= Fill.WORTH) {
            val sure = item.copy(kind = Kind.of(file))
            if (isBig) best += sure
            if (best.size > Fill.MOST) best.poll()
            if (size >= Fill.HUGE) huge += sure
            if (size >= Fill.WORTH) bySize.getOrPut(size) { ArrayList(1) } += sure
        }
        if (files % STEP == 0) onStep(fill(isDone = false))
    }

    /** A folder that is closed for apps. */
    override fun visitFileFailed(
        path: Path,
        problem: IOException,
    ) = FileVisitResult.CONTINUE.also { spare.touch() }

    override fun postVisitDirectory(
        path: Path,
        problem: IOException?,
    ): FileVisitResult {
        if (problem != null) spare.touch()
        spare.leave()
        seen.leave(path)
        return FileVisitResult.CONTINUE
    }

    fun fill(isDone: Boolean): Fill {
        val order = compareByDescending<Item> { it.amount }
        return Fill(
            storage,
            space,
            files,
            Stuffing.entries.associateWith { sums[it.ordinal] },
            Stuffing.entries.associateWith { biggest[it.ordinal].sortedWith(order) },
            huge.sortedWith(order),
            bin,
            if (isDone) bySize.values.filter { it.size > 1 } else emptyList(),
            if (isDone) spare.all() else emptyMap(),
            if (isDone) seen.sight() else Sight(),
            isDone,
        )
    }

    private companion object {
        const val STEP = 500
    }
}
