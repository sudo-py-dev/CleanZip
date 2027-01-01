package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItem7z
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.GZIPOutputStream

/** Archives that are made to fill a phone, or to end the app. */
class BombsTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val archives by lazy { Archives(root.resolve("inner"), freely = 1_000_000) }
    private val target get() = root.resolve("out")
    private val zeros = ByteArray(3_000_000)

    private object Calm : Watcher {
        override val isStopped = false

        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit

        override fun sameName(file: File) = Answer(Choice.REPLACE, true)
    }

    private fun extract(file: File): Outcome {
        val contents = archives.open(file)
        val extractor = Extractor(archives, Halves(root.resolve("halves")))
        return extractor.extract(Order(contents, contents.entries, target, null), Calm)
    }

    private fun files() = target.walk().filter { it.isFile }.toList()

    /** The list at the end says that the file has only 10 bytes. */
    private fun liar() =
        root.zip("liar.zip", "a.bin" to zeros).also { file ->
            val data = file.readBytes()
            val line = (data.size - 4 downTo 0).first { data.int(it) == 0x02014B50 }
            byteArrayOf(10, 0, 0, 0).copyInto(data, line + 24)
            file.writeBytes(data)
        }

    @Test
    fun `a bomb that tells its size is stopped before it writes`() {
        val bomb = root.zip("a.zip", "a.bin" to zeros)
        assertEquals(3_000_000L, assertThrows(Problem.TooHuge::class.java) { extract(bomb) }.size)
        assertEquals(emptyList<File>(), files())
    }

    @Test
    fun `a bomb that lies about its size is stopped on the way`() {
        val bomb = liar()
        assertEquals(10L, archives.open(bomb).size)
        assertThrows(Problem.TooHuge::class.java) { extract(bomb) }
        assertEquals(emptyList<File>(), files())
        assertEquals(emptyList<File>(), root.walk().filter { Halves.isHalf(it.name) }.toList())
    }

    @Test
    fun `a bomb that does not know its size is stopped on the way`() {
        val bomb = root.archive("a.bin.bz2", ArchiveFormat.BZIP2, "a.bin" to zeros)
        assertThrows(Problem.TooHuge::class.java) { extract(bomb) }
        assertEquals(emptyList<File>(), files())
    }

    @Test
    fun `a TAR that grows huge is not even opened, until the person says yes`() {
        val bomb = root.resolve("a.tar.gz")
        GZIPOutputStream(bomb.outputStream()).use { out -> repeat(10) { out.write(zeros) } }
        assertThrows(Problem.TooHuge::class.java) { archives.open(bomb) }
        assertEquals(0, root.resolve("inner").list()?.size)
        archives.allow(bomb)
        assertEquals("Only zeros, but all of them", 30_000_000L, archives.open(bomb).weight)
    }

    @Test
    fun `many small files that become too much together leave nothing, but an old file stays`() {
        val half = zeros.copyOf(400_000)
        val bomb = root.zip("many.zip", "keep.txt" to half, "b.bin" to half, "c.bin" to half, "d.bin" to half)
        target.mkdirs()
        target.resolve("keep.txt").writeText("old")
        val contents = archives.open(bomb)
        val lies = contents.entries.map { Entry(it.index, it.path, false, 1, null, false) }
        val order = Order(contents, lies, target, null, Manner(Choice.SKIP))
        assertThrows(Problem.TooHuge::class.java) {
            Extractor(archives, Halves(root.resolve("halves"))).extract(order, Calm)
        }
        assertEquals(listOf("keep.txt"), files().map { it.name })
        assertEquals("old", target.resolve("keep.txt").readText())
    }

    @Test
    fun `an archive that names too many files is refused, and the app goes on`() {
        val bomb = root.resolve("many.7z")
        RandomAccessFile(bomb, "rw").use { out ->
            SevenZip.openOutArchive7z().use { it.createArchive(RandomAccessFileOutStream(out), 500_001, Names()) }
        }
        assertTrue("${bomb.length()}", bomb.length() < 10_000_000)
        assertThrows(Problem.TooMany::class.java) { archives.open(bomb) }
    }

    /** Only names, and nothing in the files. */
    private class Names : IOutCreateCallback<IOutItem7z> {
        override fun setTotal(total: Long) = Unit

        override fun setCompleted(done: Long) = Unit

        override fun setOperationResult(isGood: Boolean) = Unit

        override fun getItemInformation(
            index: Int,
            factory: OutItemFactory<IOutItem7z>,
        ): IOutItem7z =
            factory.createOutItem().apply {
                propertyPath = "a"
                dataSize = 0
            }

        override fun getStream(index: Int): ISequentialInStream? = null
    }

    @Test
    fun `what the person allowed comes out`() {
        val file = root.zip("a.zip", "a.bin" to zeros)
        archives.allow(file)
        assertEquals(1, extract(file).files)
        archives.forget(file)
        assertThrows(Problem.TooHuge::class.java) { extract(file) }
    }

    @Test
    fun `a size that no phone has does no harm`() {
        val sizes = listOf(-1L, Long.MAX_VALUE, Long.MAX_VALUE).map(::sane)
        assertTrue(sizes.sum() > 0)
    }
}
