package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.File
import java.io.IOException

/** Lets the engine write one archive, under a name that nobody sees. */
internal class Writer(
    private val cores: Int,
) {
    /** Throws a [Problem]. The files are whole only when it was not stopped. */
    fun write(
        recipe: Recipe,
        things: List<Thing>,
        half: File,
        progress: Progress,
    ): List<File> {
        val partSize = recipe.partSize.takeIf { recipe.format.packer == null }
        return write(recipe.format.engine, recipe, things, half, partSize, progress)
    }

    /** The TAR becomes smaller. It is the only file in there, because neither GZ nor XZ can hold more. */
    fun pack(
        packer: ArchiveFormat,
        recipe: Recipe,
        tar: File,
        half: File,
        progress: Progress,
    ): List<File> {
        val name = recipe.target.name.substringBeforeLast('.')
        return write(packer, recipe, listOf(Thing(tar, name)), half, recipe.partSize, progress)
    }

    private fun write(
        engine: ArchiveFormat,
        recipe: Recipe,
        things: List<Thing>,
        half: File,
        partSize: Long?,
        progress: Progress,
    ): List<File> {
        val password = recipe.password?.takeIf { it.isNotEmpty() && recipe.format.canLock }
        val feeder = if (password == null) Feeder(things, progress) else LockingFeeder(things, progress, password)
        val size = things.sumOf { it.size }
        val out = PartsOut(half, partSize) { at -> feeder.stopFor(writeProblem(half, size - at, at)) }
        try {
            feeder.use {
                out.use {
                    SevenZip.openOutArchive(engine).use { archive ->
                        archive.set(engine, recipe.level, password != null, recipe.hidesNames, cores)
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
}
