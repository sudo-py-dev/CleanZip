package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.IOutCreateArchive
import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItemAllFormats
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import net.sf.sevenzipjbinding.util.ByteArrayStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** The password of the samples that WinRAR made. */
const val PASSWORD = "TestPass"

/** Real archives, made by WinRAR. */
fun File.sample(name: String): File =
    resolve(name).also { file ->
        val from = checkNotNull(Entry::class.java.getResourceAsStream("/archives/$name")) { "No sample $name" }
        from.use { input -> file.outputStream().use(input::copyTo) }
    }

fun File.zip(
    name: String,
    vararg files: Pair<String, ByteArray>,
    letters: Charset = Charsets.UTF_8,
): File =
    resolve(name).also { file ->
        ZipOutputStream(file.outputStream(), letters).use { zip ->
            files.forEach { (path, data) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(data)
            }
        }
    }

/** Made by the engine itself, in every format that it can write. */
fun File.archive(
    name: String,
    format: ArchiveFormat,
    vararg files: Pair<String, ByteArray>,
): File =
    resolve(name).also { file ->
        RandomAccessFile(file, "rw").use { out ->
            SevenZip.openOutArchive(format).use { made: IOutCreateArchive<IOutItemAllFormats> ->
                made.createArchive(RandomAccessFileOutStream(out), files.size, Give(files.asList()))
            }
        }
    }

private class Give(
    private val files: List<Pair<String, ByteArray>>,
) : IOutCreateCallback<IOutItemAllFormats> {
    override fun setTotal(total: Long) = Unit

    override fun setCompleted(done: Long) = Unit

    override fun setOperationResult(isGood: Boolean) = Unit

    override fun getItemInformation(
        index: Int,
        factory: OutItemFactory<IOutItemAllFormats>,
    ): IOutItemAllFormats =
        factory.createOutItem().apply {
            propertyPath = files[index].first
            dataSize = files[index].second.size.toLong()
        }

    override fun getStream(index: Int): ISequentialInStream = ByteArrayStream(files[index].second, false)
}

fun File.gzip(from: File): File =
    resolve("${from.name}.gz").also { file ->
        GZIPOutputStream(file.outputStream()).use { out -> from.inputStream().use { it.copyTo(out) } }
    }

/** Cuts a file into parts, as WinRAR and 7-Zip do. */
fun File.cut(into: Int): List<File> {
    val data = readBytes()
    val size = data.size / into + 1
    return data.asList().chunked(size).mapIndexed { number, part ->
        resolveSibling("$name.${(number + 1).toString().padStart(3, '0')}").apply { writeBytes(part.toByteArray()) }
    }
}
