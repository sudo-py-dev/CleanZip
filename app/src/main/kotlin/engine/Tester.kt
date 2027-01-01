package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.ISequentialOutStream

/** [broken] are the names of the files that cannot come out as they went in. */
class Tested(
    val files: Int,
    val broken: List<String>,
)

/** Reads every file of an archive to its end, and writes nothing. */
class Tester(
    private val archives: Archives,
) {
    /** Throws a [Problem]. Null when it was stopped. */
    fun test(
        contents: Contents,
        password: String?,
        progress: Progress,
        files: List<Entry> = contents.files,
    ): Tested? {
        if (password == null && files.any { it.isLocked }) throw Problem.NeedsPassword()
        val testing = Testing(files, password, progress)
        val problem =
            try {
                archives.extract(contents, password, files, testing)
                null
            } catch (problem: Problem) {
                problem
            }
        if (progress.isStopped) return null
        // Only this one means that files are broken. With another reason nothing was read at all
        if (problem != null && problem !is Problem.Unreadable) throw problem
        if (testing.isPasswordWrong) throw Problem.WrongPassword()
        val broken = testing.broken()
        if (broken.isNotEmpty()) contents.missing?.let { throw Problem.MissingPart(it) }
        // It gave up without naming a file
        if (problem != null && broken.isEmpty()) throw problem
        return Tested(files.size, broken)
    }
}

private class Testing(
    private val files: List<Entry>,
    private val password: String?,
    private val progress: Progress,
) : IArchiveExtractCallback,
    ICryptoGetTextPassword {
    private val good = HashSet<Int>()

    // why: the engine names a file first, and says later how it was
    private var now = 0
    private var total = 1L
    private var hasWrongPassword = false

    /** What the engine did not name at all is broken too: a whole block can be. */
    fun broken() = files.filter { it.index !in good }.map { it.path }

    /** Nothing that is locked could be read. A single broken file would not do that. */
    val isPasswordWrong: Boolean
        get() {
            val locked = files.filter { it.isLocked && it.size != 0L }
            return hasWrongPassword || (locked.isNotEmpty() && locked.none { it.index in good })
        }

    override fun cryptoGetTextPassword() = password.orEmpty()

    override fun setTotal(total: Long) {
        this.total = total.coerceAtLeast(1)
    }

    override fun setCompleted(done: Long) {
        if (progress.isStopped) throw Enough()
        progress.onProgress((done.toFloat() / total).coerceIn(0f, 1f), now)
    }

    override fun prepareOperation(mode: ExtractAskMode) = Unit

    override fun getStream(
        index: Int,
        mode: ExtractAskMode,
    ): ISequentialOutStream {
        now = index
        return ISequentialOutStream { data -> if (progress.isStopped) throw Enough() else data.size }
    }

    override fun setOperationResult(result: ExtractOperationResult) {
        if (result == ExtractOperationResult.OK) good += now
        if (result == ExtractOperationResult.WRONG_PASSWORD) hasWrongPassword = true
    }
}
