package com.cleanfolder.app.engine

import java.io.File

/** Something that was deleted, and still waits. */
data class Binned(
    /** Where it lies now. */
    val file: File,
    /** Where it was. */
    val home: File,
    val size: Long,
    val isFolder: Boolean,
    val daysLeft: Int,
    internal val box: File,
)

/** What went back. [left] is still in the bin. */
class PutBack(
    val made: List<File>,
    val left: List<String>,
)

/**
 * Deleted files wait on their own storage, so nothing is copied. Each lies in a box, below the same folders as before,
 * and the name of the box says when it came and how deep it lies. So nothing has to be written down, or can get lost.
 */
class Bin(
    private val storages: () -> List<File>,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun put(
        files: List<File>,
        progress: Progress,
    ): Removed {
        val left = ArrayList<String>()
        var count = 0 // why: it counts what is really gone
        files.forEachIndexed { at, file ->
            if (progress.isStopped) return Removed(count, left, isStopped = true)
            val place = file.exists() && place(file)
            if (place) count++ else left += file.name
            progress.onProgress((at + 1f) / files.size, 0)
        }
        return Removed(count, left, isStopped = false)
    }

    private fun place(file: File): Boolean {
        val storage = storages().firstOrNull { file != it && file.startsWith(it) } ?: return false
        val bin = storage.resolve(FOLDER)
        if (bin.mkdirs()) bin.resolve(".nomedia").createNewFile() // or its photos would stay in the gallery
        val way = file.relativeTo(storage)
        val box = box(bin, way.toPath().nameCount)
        val place = box.resolve(way)
        val isIn = place.parentFile?.mkdirs() == true && file.renameTo(place)
        if (!isIn) prune(box)
        return isIn
    }

    private fun box(
        bin: File,
        depth: Int,
    ) = generateSequence(1) { it + 1 }.map { bin.resolve("${clock()}-$it-$depth") }.first { !it.exists() }

    /** The newest first. */
    fun all(): List<Binned> {
        val now = clock()
        return boxes()
            .sortedByDescending { it.time }
            .mapNotNull { box ->
                val file = box.thing ?: return@mapNotNull null
                val home = box.storage.resolve(file.relativeTo(box.folder))
                val size = file.walk().filter { it.isFile }.sumOf { it.length() }
                val left = box.time.coerceAtMost(now) + KEEP - now
                val days = ((left + DAY - 1) / DAY).toInt().coerceAtLeast(1)
                Binned(file, home, size, file.isDirectory, days, box.folder)
            }
    }

    /** To where it was. When something else has its name now, both stay. */
    fun back(
        files: List<Binned>,
        progress: Progress,
    ): PutBack {
        val made = ArrayList<File>()
        val left = ArrayList<String>()
        files.forEachIndexed { at, binned ->
            val folder = binned.home.parentFile
            val target = SafeName.free(binned.home)
            val isBack =
                !progress.isStopped &&
                    folder != null &&
                    (folder.isDirectory || folder.mkdirs()) &&
                    binned.file.renameTo(target)
            if (isBack) made += target else left += binned.home.name
            if (isBack) prune(binned.box)
            progress.onProgress((at + 1f) / files.size, 0)
        }
        return PutBack(made, left)
    }

    /** There is no way back from here. */
    fun remove(
        files: List<Binned>,
        progress: Progress,
    ) = Remover().remove(files.map { it.box }, progress)

    /** What waited long enough goes. What came at a time that is still to come, by a wrong clock, waits from now on. */
    fun clean() {
        val now = clock()
        boxes().forEach { box ->
            when {
                box.thing == null -> prune(box.folder)
                box.time > now -> box.folder.renameTo(box(box.folder.resolveSibling(""), box.depth))
                now - box.time >= KEEP -> Remover().remove(listOf(box.folder), Silent)
            }
        }
    }

    private class Box(
        val folder: File,
        val storage: File,
        val time: Long,
        val depth: Int,
    ) {
        /** Null when it was taken out by hand. */
        val thing
            get() = (1..depth).fold<Int, File?>(folder) { place, _ -> place?.listFiles()?.singleOrNull() }
    }

    private fun boxes() =
        storages().flatMap { storage ->
            storage.resolve(FOLDER).listFiles().orEmpty().mapNotNull { folder ->
                val (time, _, depth) = NAME.matchEntire(folder.name)?.destructured ?: return@mapNotNull null
                Box(folder, storage, time.toLong(), depth.toInt())
            }
        }

    /** Only empty folders can be deleted this way, so a file that is still there stays. */
    private fun prune(box: File) = box.walkBottomUp().filter { it.isDirectory }.forEach { it.delete() }

    private object Silent : Progress {
        override val isStopped = false

        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit
    }

    companion object {
        const val FOLDER = ".CleanFolder"
        const val DAYS = 7
        private const val DAY = 86_400_000L
        private const val KEEP = DAYS * DAY
        private val NAME = Regex("(\\d{1,18})-(\\d{1,9})-([1-9]\\d{0,3})")
    }
}
