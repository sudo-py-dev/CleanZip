package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItemAllFormats
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.SevenZipException
import net.sf.sevenzipjbinding.impl.OutItemFactory
import java.io.Closeable
import java.io.FileInputStream
import java.io.IOException
import java.util.Collections
import java.util.Date

/** Gives the engine one file after the other. It asks from several threads at once. */
internal open class Feeder(
    private val things: List<Thing>,
    private val progress: Progress,
    /** The numbers of the files that stay, when an archive is changed. They come first. */
    private val old: List<Int> = emptyList(),
) : IOutCreateCallback<IOutItemAllFormats>,
    Closeable {
    private val open = Collections.synchronizedSet(HashSet<FileInputStream>())

    @Volatile
    private var total = 1L // why: the engine says it once, before the rest

    @Volatile
    private var reached = 0 // why: only to tell how far it is

    @Volatile
    var problem: Problem? = null // why: only this can be thrown through the engine and still be known behind it
        private set

    override fun setTotal(total: Long) {
        this.total = total.coerceAtLeast(1)
    }

    override fun setCompleted(done: Long) {
        goOn()
        progress.onProgress((done.toFloat() / total).coerceIn(0f, 1f), reached)
    }

    private fun goOn() {
        if (progress.isStopped || problem != null) throw Enough()
    }

    override fun getItemInformation(
        index: Int,
        factory: OutItemFactory<IOutItemAllFormats>,
    ): IOutItemAllFormats {
        if (index < old.size) return factory.createOutItem(old[index])
        return factory.createOutItem().apply {
            val thing = things[index - old.size]
            propertyPath = thing.path
            propertyIsDir = thing.isFolder
            // Or nobody may open the file on a computer with Linux or a Mac
            propertyPosixAttributes = if (thing.isFolder) FOLDER_MODE else FILE_MODE
            propertyAttributes = if (thing.isFolder) FOLDER_MODE.forZip(0x10) else FILE_MODE.forZip(0x20)
            propertyLastModificationTime = Date(thing.time)
            dataSize = thing.size
        }
    }

    override fun getStream(index: Int): ISequentialInStream? {
        goOn()
        reached = index
        val thing = things.getOrNull(index - old.size) ?: return null
        if (thing.isFolder) return null
        return try {
            Reading(thing, FileInputStream(thing.file).also { open += it })
        } catch (_: IOException) {
            stopFor(Problem.CannotRead(thing.file.name))
        }
    }

    override fun setOperationResult(isGood: Boolean) = Unit

    @Synchronized
    fun stopFor(reason: Problem): Nothing {
        if (problem == null) problem = reason
        throw Enough()
    }

    override fun close() = synchronized(open) { open.forEach { it.close() } }

    /** The rights for Unix in the upper half, and in the lower one what Windows calls a folder or a file. */
    private fun Int.forZip(windows: Int) = (this shl 16) or HAS_UNIX or windows

    private companion object {
        const val FOLDER_MODE = 0x41ED // drwxr-xr-x
        const val FILE_MODE = 0x81A4 // -rw-r--r--
        const val HAS_UNIX = 0x8000
    }

    /** Exactly as many bytes as the archive will say. A file that became shorter meanwhile ends the work. */
    private inner class Reading(
        private val thing: Thing,
        private val from: FileInputStream,
    ) : ISequentialInStream {
        private var left = thing.size // why: it counts down

        override fun read(data: ByteArray): Int {
            goOn()
            if (left == 0L) return 0
            val count =
                try {
                    from.read(data, 0, minOf(data.size.toLong(), left).toInt())
                } catch (_: IOException) {
                    -1
                }
            if (count < 0) stopFor(Problem.CannotRead(thing.file.name))
            left -= count
            return count
        }

        override fun close() {
            from.close()
            open -= from
        }
    }
}

/** The engine locks the archive when the one who feeds it knows a password. */
internal class LockingFeeder(
    things: List<Thing>,
    progress: Progress,
    private val password: String,
    old: List<Int> = emptyList(),
) : Feeder(things, progress, old),
    ICryptoGetTextPassword {
    override fun cryptoGetTextPassword() = password
}

/** Thrown through the engine to end its work. */
internal class Enough : SevenZipException("Enough")
