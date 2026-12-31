package com.cleanzip.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.IOutCreateArchive
import net.sf.sevenzipjbinding.IOutFeatureSetEncryptHeader
import net.sf.sevenzipjbinding.IOutItemAllFormats
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.File
import java.io.IOException

/** What CleanZip makes. Never RAR: its license forbids it. */
enum class Format(
    val ending: String,
    internal val engine: ArchiveFormat,
) {
    ZIP("zip", ArchiveFormat.ZIP),
    SEVEN_ZIP("7z", ArchiveFormat.SEVEN_ZIP),
    TAR("tar", ArchiveFormat.TAR),
    ;

    /** As people write it. */
    val title get() = if (this == SEVEN_ZIP) ending else ending.uppercase()

    val canLock get() = this != TAR

    /** A ZIP knows only the signs of an English keyboard in its password. */
    fun takes(password: String) = this != ZIP || (password.length <= MOST_SIGNS && password.all { it in ' '..'~' })

    private companion object {
        const val MOST_SIGNS = 99
    }
}

enum class Level { NONE, FAST, NORMAL, SMALLEST }

/** What to make. [sources] are files and folders of one folder, [target] is the new archive. */
class Recipe(
    val sources: List<File>,
    val target: File,
    val format: Format,
    val level: Level = Level.NORMAL,
    val password: String? = null,
    /** Only a 7z can lock the names of the files too. */
    val hidesNames: Boolean = false,
    /** The bytes of one part. Null: one file. */
    val partSize: Long? = null,
    val deletesSources: Boolean = false,
)

/** [files] is the new archive, or its parts. [count] files are in it, which had [before] bytes. */
class Made(
    val files: List<File>,
    val count: Int,
    val before: Long,
) {
    val weight = files.sumOf { it.length() }
}

class Compressor(
    archives: Archives,
    private val halves: Halves,
    private val cores: Int = Runtime.getRuntime().availableProcessors(),
) {
    private val originals = Originals(archives)

    /** Throws a [Problem]. Null when it was stopped: then nothing is new, and nothing is gone. */
    fun compress(
        recipe: Recipe,
        progress: Progress,
    ): Made? {
        val things = Thing.all(recipe.sources)
        val folder = recipe.target.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        check(recipe, things, folder)
        val half = halves.begin(folder, recipe.target.name)
        try {
            val first = if (recipe.deletesSources) Stretch(progress, 0f, MAKING) else progress
            val files = write(recipe, things, half, first)
            if (progress.isStopped) return null
            val made = name(files, recipe)
            if (recipe.deletesSources &&
                !originals.delete(recipe, things, made, Stretch(progress, MAKING, 1f))
            ) {
                return null
            }
            return Made(made, things.count { !it.isFolder }, things.sumOf { it.size })
        } finally {
            halves.end(half)
        }
    }

    /** Without compression the size is known before. */
    private fun check(
        recipe: Recipe,
        things: List<Thing>,
        folder: File,
    ) {
        if (recipe.format != Format.TAR && recipe.level != Level.NONE) return
        val missing = things.sumOf { it.size } - folder.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
    }

    private fun write(
        recipe: Recipe,
        things: List<Thing>,
        half: File,
        progress: Progress,
    ): List<File> {
        val password = recipe.password?.takeIf { it.isNotEmpty() && recipe.format.canLock }
        val feeder = if (password == null) Feeder(things, progress) else LockingFeeder(things, progress, password)
        val size = things.sumOf { it.size }
        val out = PartsOut(half, recipe.partSize) { at -> feeder.stopFor(writeProblem(half, size - at, at)) }
        try {
            feeder.use {
                out.use {
                    SevenZip.openOutArchive(recipe.format.engine).use { archive ->
                        archive.set(recipe, isLocked = password != null)
                        archive.createArchive(out, things.size, feeder)
                    }
                }
            }
        } catch (_: SevenZipException) {
            if (!progress.isStopped) throw feeder.problem ?: Problem.NotMade()
        } catch (_: IOException) {
            throw writeProblem(half, size, 0)
        }
        return out.files
    }

    /** Best is limited: with the dictionary of a computer a phone has no memory left, and ends the app. */
    private fun IOutCreateArchive<IOutItemAllFormats>.set(
        recipe: Recipe,
        isLocked: Boolean,
    ) {
        if (recipe.format == Format.TAR) return
        val strength = mapOf(Level.NONE to 0, Level.FAST to 1, Level.NORMAL to 5, Level.SMALLEST to 7)
        setProperty("x", strength.getValue(recipe.level).toString())
        val isSmallest = recipe.level == Level.SMALLEST
        if (recipe.format == Format.ZIP) {
            setProperty("cu", "on") // names in every language
            if (isLocked) setProperty("em", "AES256")
            setProperty("mt", cores.toString())
        } else {
            if (recipe.level != Level.NONE) setProperty("d", if (isSmallest) "32m" else "8m")
            setProperty("mt", (if (isSmallest) 2 else cores.coerceAtMost(4)).toString())
            if (isLocked && this is IOutFeatureSetEncryptHeader) setHeaderEncryption(recipe.hidesNames)
        }
    }

    /** Its real name, and never the one of a file that exists. */
    private fun name(
        files: List<File>,
        recipe: Recipe,
    ): List<File> {
        val target = SafeName.freeArchive(recipe.target)
        val names = if (files.size == 1) listOf(target) else files.indices.map { partOf(target, it + 1) }
        val done = files.zip(names).takeWhile { (half, name) -> half.renameTo(name) }
        if (done.size == files.size) return names
        done.forEach { (_, name) -> name.delete() }
        throw Problem.CannotWrite()
    }

    private companion object {
        /** So much of the way is the making, and the rest is the check. */
        const val MAKING = 0.7f
    }
}
