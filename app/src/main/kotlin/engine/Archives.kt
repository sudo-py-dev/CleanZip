package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.IInArchive
import net.sf.sevenzipjbinding.PropID
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Date
import java.util.concurrent.ConcurrentHashMap

/**
 * Reads archives with 7-Zip. Each call opens the file and closes it again, so nothing stays open when a person walks on.
 * [innerFolder] is for the TAR inside a .tar.gz, which has to be unpacked to be read.
 */
class Archives(
    private val innerFolder: File,
    private val freely: Long = Limit.FREELY,
) {
    /** The person knows that these become huge, and wants it. */
    private val allowed = ConcurrentHashMap.newKeySet<String>()

    fun allow(file: File) {
        allowed += file.path
    }

    /** For all that comes out of [file], which has so many bytes as [weight], into [folder]. */
    internal fun limit(
        file: File,
        weight: Long,
        folder: File,
    ) = Limit(if (file.path in allowed) Long.MAX_VALUE else maxOf(freely, weight * Limit.MOST_TIMES), folder)

    /** Throws a [Problem]. */
    fun open(
        file: File,
        password: String? = null,
    ): Contents =
        reading(file, password) { archive, parts ->
            val format = Format.entries.find { it.engine == archive.archiveFormat }
            // Neither the parts of a split archive nor the TAR in a .tar.gz can be changed in their place
            val isAlone = parts.count == 1 && !Names.holdsTar(file.name) && Names.firstPart(file) == file
            Contents(
                file,
                archive.entries(Names.folderFor(file.name)),
                parts.weight,
                parts.missing,
                format.takeIf { isAlone && !Names.isPart(file.name) },
            )
        }

    /** Gives the chosen files one after the other to [receiver]. */
    internal fun extract(
        contents: Contents,
        password: String?,
        chosen: List<Entry>,
        receiver: IArchiveExtractCallback,
    ) = with(contents, password) { archive ->
        archive.extract(chosen.map { it.index }.sorted().toIntArray(), false, receiver)
    }

    /** The files are known only by their numbers. In an archive that changed meanwhile these are other files. */
    internal fun <T> with(
        contents: Contents,
        password: String?,
        use: (IInArchive) -> T,
    ): T {
        if (contents.isOld()) throw Problem.Changed()
        return reading(contents.file, password) { archive, _ -> use(archive) }
    }

    /** What was unpacked only to read [file]. */
    fun forget(file: File) {
        allowed -= file.path
        innerOf(file).delete()
    }

    /** What an earlier start of the app left goes once, before the first new one comes. */
    private val isClean by lazy { innerFolder.deleteRecursively() }

    fun forgetAll() = isClean

    private fun innerOf(file: File) =
        innerFolder.resolve("${file.path.hashCode()}-${file.length()}-${file.lastModified()}.tar")

    private fun <T> reading(
        file: File,
        password: String?,
        use: (IInArchive, Parts) -> T,
    ): T {
        val tar = if (Names.holdsTar(file.name)) innerTar(file) else null
        val parts = Parts(tar ?: file, password)
        return try {
            parts.use { SevenZip.openInArchive(null, it.start(), it).use { archive -> use(archive, it) } }
        } catch (_: SevenZipException) {
            throw when {
                parts.wasAsked && password == null -> Problem.NeedsPassword()
                parts.wasAsked -> Problem.WrongPassword()
                else -> parts.missing?.let { Problem.MissingPart(it) } ?: Problem.Unreadable()
            }
        } catch (_: IOException) {
            throw Problem.Unreadable()
        }
    }

    /** The bytes of [file] with all its parts, as they lie on the phone. */
    internal fun weightOf(file: File) =
        Parts(file, null).use {
            it.start()
            it.weight
        }

    /** Unpacked once, and kept until the archive is closed. */
    private fun innerTar(file: File): File {
        forgetAll()
        val tar = innerOf(file)
        if (tar.isFile) return tar
        innerFolder.mkdirs()
        val limit = limit(file, weightOf(file), innerFolder)
        val half = File.createTempFile("half", null, innerFolder)
        val parts = Parts(file, null)
        var reason: Problem? = null // why: the engine turns every error into its own
        try {
            parts.use {
                half.outputStream().use { out ->
                    unpackOne(it, out) { count -> limit.after(count).also { reason = it } }
                }
            }
            half.renameTo(tar)
        } catch (_: SevenZipException) {
            throw reason
                ?: if (innerFolder.usableSpace < NEARLY_FULL) Problem.NoSpace(NEARLY_FULL) else Problem.Unreadable()
        } finally {
            half.delete()
        }
        return tar
    }

    private fun unpackOne(
        parts: Parts,
        out: OutputStream,
        problemAfter: (Int) -> Problem?,
    ) = SevenZip.openInArchive(null, parts.start(), parts).use { archive ->
        archive.extractSlow(0) { data ->
            try {
                out.write(data)
                if (problemAfter(data.size) != null) throw Enough()
                data.size
            } catch (e: IOException) {
                throw SevenZipException(e)
            }
        }
    }

    private fun IInArchive.entries(fallback: String): List<Entry> {
        if (numberOfItems > MOST_FILES) throw Problem.TooMany()
        val stored = List(numberOfItems) { (getProperty(it, PropID.PATH) as? String).orEmpty().ifEmpty { fallback } }
        return OldLetters.repaired(stored).mapIndexed { at, path ->
            Entry(
                at,
                path,
                getProperty(at, PropID.IS_FOLDER) == true,
                (getProperty(at, PropID.SIZE) as? Number)?.toLong()?.let(::sane),
                (getProperty(at, PropID.LAST_MODIFICATION_TIME) as? Date)?.time,
                getProperty(at, PropID.ENCRYPTED) == true,
                stored[at],
            )
        }
    }

    private companion object {
        const val MOST_FILES = 500_000 // why: a tiny archive can name millions, and a phone cannot hold them
    }
}
