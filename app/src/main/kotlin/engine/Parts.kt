package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IArchiveOpenCallback
import net.sf.sevenzipjbinding.IArchiveOpenVolumeCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.IInStream
import net.sf.sevenzipjbinding.PropID
import net.sf.sevenzipjbinding.SevenZipException
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile

/** Gives the engine the parts of one archive, and the password when it asks for one. */
internal class Parts(
    private val first: File,
    private val password: String?,
) : IArchiveOpenCallback,
    IArchiveOpenVolumeCallback,
    ICryptoGetTextPassword,
    Closeable {
    private val open = LinkedHashMap<String, RandomAccessFile>()

    /** The engine asks for the next part by the name of the last one. */
    private var last = first.name // why: it goes on with each part
    var missing: String? = null // why: only the engine knows how many parts there are
        private set
    var wasAsked = false // why: the engine tells only by asking that the archive is locked
        private set

    val count get() = open.size
    val weight get() = open.values.sumOf { it.length() }

    fun start(): IInStream {
        val joined = JoinedParts.of(first, ::file) ?: return RandomAccessFileInStream(file(first))
        // It is one file now. With the name of a part the engine would look for the other parts again
        last = first.name.removeSuffix(".001")
        return joined
    }

    private fun file(part: File) = open.getOrPut(part.name) { RandomAccessFile(part, "r") }

    override fun getStream(name: String): IInStream? {
        val part = first.resolveSibling(File(name).name)
        if (!part.isFile) {
            missing = part.name
            return null
        }
        last = part.name
        return RandomAccessFileInStream(file(part))
    }

    override fun getProperty(id: PropID): Any? = if (id == PropID.NAME) last else null

    override fun cryptoGetTextPassword(): String {
        wasAsked = true
        return password ?: throw SevenZipException("No password")
    }

    override fun setTotal(
        files: Long?,
        bytes: Long?,
    ) = Unit

    override fun setCompleted(
        files: Long?,
        bytes: Long?,
    ) = Unit

    override fun close() = open.values.forEach { it.close() }
}
