package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import java.io.File

/** What CleanFolder makes. Never RAR: its license forbids it. */
enum class Format(
    val ending: String,
    internal val engine: ArchiveFormat,
    /** Makes the finished TAR smaller. A TAR alone only puts files together. */
    internal val packer: ArchiveFormat? = null,
) {
    ZIP("zip", ArchiveFormat.ZIP),
    SEVEN_ZIP("7z", ArchiveFormat.SEVEN_ZIP),
    TAR("tar", ArchiveFormat.TAR),
    TAR_GZ("tar.gz", ArchiveFormat.TAR, ArchiveFormat.GZIP),
    TAR_XZ("tar.xz", ArchiveFormat.TAR, ArchiveFormat.XZ),
    ;

    /** As people write it. */
    val title get() = if (this == SEVEN_ZIP) ending else ending.uppercase()

    val canLock get() = engine != ArchiveFormat.TAR

    /** Which of them make a difference. Who wants a TAR that is not smaller takes a TAR. */
    val levels: List<Level>
        get() =
            when {
                canLock -> Level.entries
                packer != null -> Level.entries - Level.NONE
                else -> emptyList()
            }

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
    cores: Int = Runtime.getRuntime().availableProcessors(),
) {
    private val writer = Writer(cores)
    private val originals = Originals(archives)

    /** Throws a [Problem]. Null when it was stopped: then nothing is new, and nothing is gone. */
    fun compress(
        recipe: Recipe,
        progress: Progress,
    ): Made? = compress(recipe, Thing.all(recipe.sources), progress)

    internal fun compress(
        recipe: Recipe,
        things: List<Thing>,
        progress: Progress,
    ): Made? {
        val folder = recipe.target.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        check(recipe, things, folder)
        val half = halves.begin(folder, recipe.target.name)
        val tar = recipe.format.packer?.let { halves.begin(folder, recipe.target.name) }
        try {
            val first = if (recipe.deletesSources) Stretch(progress, 0f, MAKING) else progress
            val files = write(recipe, things, half, tar, first) ?: return null
            val made = name(files, recipe)
            if (recipe.deletesSources &&
                !originals.delete(recipe, things, made, tar, Stretch(progress, MAKING, 1f))
            ) {
                return null
            }
            return Made(made, things.count { !it.isFolder }, things.sumOf { it.size })
        } finally {
            halves.end(half)
            tar?.let(halves::end)
        }
    }

    /** Without compression the size is known before. A TAR needs it too, also when it is packed afterwards. */
    private fun check(
        recipe: Recipe,
        things: List<Thing>,
        folder: File,
    ) {
        if (recipe.format.canLock && recipe.level != Level.NONE) return
        val missing = things.sumOf { it.size } - folder.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
    }

    /** Null when it was stopped. A [tar] is packed in a second step, because the engine cannot do both at once. */
    private fun write(
        recipe: Recipe,
        things: List<Thing>,
        half: File,
        tar: File?,
        progress: Progress,
    ): List<File>? {
        val packer = recipe.format.packer
        val files =
            if (packer == null || tar == null) {
                writer.write(recipe, things, half, progress)
            } else {
                writer.write(recipe, things, tar, Stretch(progress, 0f, JOINING))
                if (progress.isStopped) return null
                writer.pack(packer, recipe, tar, half, Stretch(progress, JOINING, 1f, things.size))
            }
        return files.takeIf { !progress.isStopped }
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

        /** A TAR is only copied together, and that is quick beside packing it. */
        const val JOINING = 0.2f
    }
}
