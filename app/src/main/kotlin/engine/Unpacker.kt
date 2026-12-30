package com.cleanzip.app.engine

import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.ISequentialOutStream
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** A file while it is written. It gets its name only when it is whole. */
private class Half(
    val entry: Entry,
    val target: File,
    val half: File,
    val out: FileOutputStream,
)

/** Takes the files from the engine, and writes them into [base]. */
internal class Unpacker(
    private val order: Order,
    private val base: File,
    private val watcher: Watcher,
) : IArchiveExtractCallback,
    ICryptoGetTextPassword,
    Closeable {
    private val entries = order.chosen.associateBy { it.index }
    private val written = HashSet<String>() // in small letters, as the storage of a phone sees them
    private val newFolders = ArrayList<File>()
    private val broken = ArrayList<String>()
    private val refused = ArrayList<String>()

    // why: the engine calls one after the other, and each call goes on where the last one ended
    private var now: Half? = null
    private var forAll: Choice? = null
    private var total = 1L
    private var bytes = 0L
    private var reached = 0
    var problem: Problem? = null
        private set

    val hasBroken get() = broken.isNotEmpty()

    override fun cryptoGetTextPassword(): String = order.password ?: stopFor(Problem.NeedsPassword())

    override fun setTotal(total: Long) {
        this.total = total.coerceAtLeast(1)
    }

    override fun setCompleted(done: Long) {
        if (watcher.isStopped) throw Enough()
        watcher.onProgress((done.toFloat() / total).coerceIn(0f, 1f), reached)
    }

    override fun prepareOperation(mode: ExtractAskMode) = Unit

    override fun getStream(
        index: Int,
        mode: ExtractAskMode,
    ): ISequentialOutStream? {
        if (watcher.isStopped) throw Enough()
        val entry = entries[index]
        if (mode != ExtractAskMode.EXTRACT || entry == null) return null
        reached = index
        val place = SafeName.placeIn(base, entry.path)
        if (place == null) {
            refused += entry.path
            return null
        }
        if (entry.isFolder) {
            make(place)
            return null
        }
        val target = freeOrChosen(place) ?: return null
        make(target.absoluteFile.parentFile ?: base)
        return begin(entry, target)
    }

    private fun begin(
        entry: Entry,
        target: File,
    ): ISequentialOutStream {
        val half = target.resolveSibling(".cleanzip-${entry.index}.half")
        val out =
            try {
                FileOutputStream(half)
            } catch (_: IOException) {
                stopFor(Problem.CannotWrite())
            }
        now = Half(entry, target, half, out)
        return ISequentialOutStream { data ->
            if (watcher.isStopped) throw Enough()
            try {
                out.write(data)
            } catch (_: IOException) {
                val isFull = base.usableSpace < Archives.NEARLY_FULL + data.size
                stopFor(if (isFull) Problem.NoSpace(entry.size ?: data.size.toLong()) else Problem.CannotWrite())
            }
            data.size
        }
    }

    /** Null when the person wants to keep the old file. */
    private fun freeOrChosen(place: File): File? {
        if (!place.exists()) return place
        // Two files of this archive with one name, such as A.txt and a.txt, or a folder: nobody has to be asked
        if (place.path.lowercase() in written || place.isDirectory) return SafeName.free(place)
        val choice =
            forAll ?: watcher.sameName(place).let { answer ->
                if (answer.isForAll) forAll = answer.choice
                answer.choice
            }
        if (watcher.isStopped) throw Enough()
        return when (choice) {
            Choice.REPLACE -> place
            Choice.KEEP_BOTH -> SafeName.free(place)
            Choice.SKIP -> null
        }
    }

    private fun make(folder: File) {
        val missing = generateSequence(folder) { it.parentFile }.takeWhile { !it.exists() }.toList()
        missing.asReversed().forEach { if (it.mkdir()) newFolders += it }
        if (!folder.isDirectory) stopFor(Problem.CannotWrite())
    }

    override fun setOperationResult(result: ExtractOperationResult) {
        val done = now ?: return
        now = null
        done.out.close()
        if (result == ExtractOperationResult.OK) return finish(done)
        done.half.delete()
        val isLock = result == ExtractOperationResult.WRONG_PASSWORD || (done.entry.isLocked && written.isEmpty())
        if (isLock) stopFor(Problem.WrongPassword())
        broken += done.entry.path
    }

    private fun finish(done: Half) {
        if (!done.half.renameTo(done.target)) {
            done.half.delete()
            stopFor(Problem.CannotWrite())
        }
        done.entry.time?.let(done.target::setLastModified)
        written += done.target.path.lowercase()
        bytes += done.target.length()
    }

    private fun stopFor(reason: Problem): Nothing {
        problem = reason
        throw Enough()
    }

    override fun close() {
        now?.let {
            it.out.close()
            it.half.delete()
        }
        now = null
    }

    /** Only the ones it made. A folder with a file in it cannot be deleted this way. */
    fun removeEmptyFolders() = newFolders.asReversed().forEach { it.delete() }

    fun outcome() = Outcome(order.target, written.size, bytes, broken, refused, watcher.isStopped)
}
