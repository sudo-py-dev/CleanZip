package com.cleanzip.app.files

import com.cleanzip.app.engine.Bin
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.PriorityQueue

/** What a storage is full of. */
enum class Stuffing {
    MOVIES,
    PICTURES,
    MUSIC,
    ARCHIVES,
    DOCUMENTS,
    OTHERS,
    ;

    companion object {
        private val documents =
            setOf(
                "pdf",
                "doc",
                "docx",
                "xls",
                "xlsx",
                "ppt",
                "pptx",
                "odt",
                "ods",
                "odp",
                "txt",
                "rtf",
                "csv",
                "epub",
                "md",
            )

        fun of(name: String) =
            when (Kind.of(name)) {
                Kind.MOVIE -> MOVIES
                Kind.PICTURE -> PICTURES
                Kind.MUSIC -> MUSIC
                Kind.ARCHIVE -> ARCHIVES
                else -> if (name.substringAfterLast('.', "").lowercase() in documents) DOCUMENTS else OTHERS
            }
    }
}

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
    val isDone: Boolean = false,
) {
    /** What no app is shown: the apps, their data, and Android. Known at the end. */
    val hidden get() = if (isDone && space != null) (space.used - sums.values.sum() - bin).coerceAtLeast(0) else 0

    /** Without what is not there any more. The sums stay until it is counted again. */
    fun present() =
        copy(
            biggest = biggest.mapValues { (_, items) -> items.filter { it.file.exists() } },
            huge = huge.filter { it.file.exists() },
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
    private val sums = LongArray(Stuffing.entries.size)
    private val biggest = Stuffing.entries.map { PriorityQueue<Item>(compareBy { it.amount }) }
    private val huge = ArrayList<Item>()
    private val bySize = HashMap<Long, MutableList<Item>>()
    private var files = 0 // why: it counts
    private var bin = 0L // why: the same

    override fun visitFile(
        path: Path,
        facts: BasicFileAttributes,
    ): FileVisitResult {
        if (isStopped()) return FileVisitResult.TERMINATE
        if (!facts.isRegularFile) return FileVisitResult.CONTINUE
        if (path.startsWith(inBin)) bin += facts.size() else count(path, facts)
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
        val best = biggest[kind.ordinal]
        val isBig = best.size < Fill.MOST || size > (best.peek()?.amount ?: 0)
        if (isBig || size >= Fill.WORTH) {
            val item = Item(path.toFile(), Kind.of(name), size, facts.lastModifiedTime().toMillis())
            if (isBig) best += item
            if (best.size > Fill.MOST) best.poll()
            if (size >= Fill.HUGE) huge += item
            if (size >= Fill.WORTH) bySize.getOrPut(size) { ArrayList(1) } += item
        }
        if (files % STEP == 0) onStep(fill(isDone = false))
    }

    /** A folder that is closed for apps. */
    override fun visitFileFailed(
        path: Path,
        problem: IOException,
    ) = FileVisitResult.CONTINUE

    override fun postVisitDirectory(
        path: Path,
        problem: IOException?,
    ) = FileVisitResult.CONTINUE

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
            isDone,
        )
    }

    private companion object {
        const val STEP = 500
    }
}
