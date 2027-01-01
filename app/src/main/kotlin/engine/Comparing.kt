package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.ISequentialOutStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.FileInputStream
import java.io.IOException

/** Reads a new archive, and compares each file in it with its original, byte by byte. Nothing is written. */
internal class Comparing(
    private val contents: Contents,
    things: List<Thing>,
    private val password: String?,
    private val progress: Progress,
) : IArchiveExtractCallback,
    ICryptoGetTextPassword,
    Closeable {
    private val originals = things.filter { !it.isFolder }.associateBy { it.path }
    private val same = HashSet<String>()

    // why: the engine names a file first, then gives its bytes, and says later that it is done
    private var now: Pair<Thing, DataInputStream>? = null
    private var isSame = false
    private var total = 1L

    /** True only when every single one was found and is the same. */
    val isWhole get() = same.size == originals.size

    override fun cryptoGetTextPassword() = password.orEmpty()

    override fun setTotal(total: Long) {
        this.total = total.coerceAtLeast(1)
    }

    override fun setCompleted(done: Long) {
        if (progress.isStopped) throw Enough()
        progress.onProgress((done.toFloat() / total).coerceIn(0f, 1f), same.size)
    }

    override fun prepareOperation(mode: ExtractAskMode) = Unit

    override fun getStream(
        index: Int,
        mode: ExtractAskMode,
    ): ISequentialOutStream? {
        close()
        val original = originals[contents.entries[index].path] ?: return null
        val file =
            try {
                DataInputStream(FileInputStream(original.file).buffered())
            } catch (_: IOException) {
                return null // it is gone, so it is not the same
            }
        now = original to file
        isSame = true
        return ISequentialOutStream { data ->
            if (progress.isStopped) throw Enough()
            isSame = isSame && file.hasNext(data)
            data.size
        }
    }

    override fun setOperationResult(result: ExtractOperationResult) {
        val (original, file) = now ?: return
        val isAtEnd = isSame && file.read() < 0
        if (result == ExtractOperationResult.OK && isAtEnd && original.isUnchanged()) same += original.path
        close()
    }

    override fun close() {
        now?.second?.close()
        now = null
    }
}

/** The next bytes in here are just like [data]. */
internal fun DataInputStream.hasNext(data: ByteArray) =
    try {
        ByteArray(data.size).also(::readFully).contentEquals(data)
    } catch (_: IOException) {
        false
    }
