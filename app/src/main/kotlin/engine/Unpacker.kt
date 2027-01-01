package com.cleanfolder.app.engine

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
    val out: FileOutputStream,
)

/** Takes the files from the engine, and writes them into [base]. */
internal class Unpacker(
    private val order: Order,
    private val base: File,
    /** Where a file is until it is whole. */
    private val half: File,
    private val limit: Limit,
    private val watcher: Watcher,
) : IArchiveExtractCallback,
    ICryptoGetTextPassword,
    Closeable {
    private val entries = order.chosen.associateBy { it.index }
    private val written = HashSet<String>() // in small letters, as the storage of a phone sees them
    private val newFolders = ArrayList<File>()
    private val newFiles = ArrayList<File>()
    private val broken = ArrayList<String>()
    private val refused = ArrayList<String>()
    private val seen = HashSet<Int>()

    // why: the engine calls one after the other, and each call goes on where the last one ended
    private var now: Half? = null
    private var forAll: Choice? = order.manner.clash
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
        seen += index
        val isFlat = order.manner.isFlat
        if (isFlat && entry.isFolder) return null
        val path = if (isFlat && !entry.leadsOut()) entry.path.split('/', '\\').last() else entry.path
        val place = SafeName.placeIn(base, path)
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

    /** Flat or not, a name that wants out of the folder is refused. */
    private fun Entry.leadsOut() = SafeName.placeIn(base, path) == null

    private fun begin(
        entry: Entry,
        target: File,
    ): ISequentialOutStream {
        val out =
            try {
                FileOutputStream(half)
            } catch (_: IOException) {
                stopFor(Problem.CannotWrite())
            }
        now = Half(entry, target, out)
        return ISequentialOutStream { data ->
            if (watcher.isStopped) throw Enough()
            try {
                out.write(data)
            } catch (_: IOException) {
                stopFor(writeProblem(half, entry.size ?: data.size.toLong(), half.length()))
            }
            limit.after(data.size)?.let(::stopFor)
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
        val keeps = order.manner.keepsBroken && half.length() > 0
        if (!keeps) half.delete()
        if (result == ExtractOperationResult.WRONG_PASSWORD) stopFor(Problem.WrongPassword())
        checkPassword(done.entry)
        broken += done.entry.path
        // A good file that is there never gives way to a broken one
        if (keeps && !half.renameTo(SafeName.free(done.target))) stopFor(Problem.CannotWrite())
    }

    /** The very first is broken, and it is locked: then it is the password. */
    private fun checkPassword(entry: Entry) {
        if (entry.isLocked && bytes == 0L) stopFor(Problem.WrongPassword())
    }

    /** When a whole block of an archive is broken, the engine does not name the files. Nobody may miss them unknowing. */
    fun lookForLost() {
        val lost = entries.values.filter { !it.isFolder && it.index !in seen }
        lost.firstOrNull { it.size != 0L }?.let(::checkPassword)
        broken += lost.map { it.path }
    }

    private fun finish(done: Half) {
        val isNew = !done.target.exists()
        if (!half.renameTo(done.target)) {
            half.delete()
            stopFor(Problem.CannotWrite())
        }
        if (isNew) newFiles += done.target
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
            half.delete()
        }
        now = null
    }

    /** Not those that took the place of an old one. */
    fun removeNew() = newFiles.forEach { it.delete() }

    /** Only the ones it made. A folder with a file in it cannot be deleted this way. */
    fun removeEmptyFolders() = newFolders.asReversed().forEach { it.delete() }

    fun outcome() = Outcome(order.target, written.size, bytes, broken, refused, watcher.isStopped)
}
