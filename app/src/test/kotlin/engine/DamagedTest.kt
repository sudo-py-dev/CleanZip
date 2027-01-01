package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

/** Archives with wrong bytes anywhere. The engine may refuse them, but it never ends the app or leaves the folder. */
class DamagedTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val archives by lazy { Archives(root.resolve("inner"), freely = 20_000_000) }

    private object Calm : Watcher {
        override val isStopped = false

        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit

        override fun sameName(file: File) = Answer(Choice.REPLACE, true)
    }

    private fun good(): List<File> {
        val data = Random(1).nextBytes(3_000)
        val files = arrayOf("a.txt" to ByteArray(20_000), "b/c.bin" to data, "\u05D0.txt" to data.copyOf(50))
        return listOf("rar4.rar", "rar5.rar", "rar5-locked.rar", "rar4-hidden.rar").map(root::sample) +
            root.archive("a.zip", ArchiveFormat.ZIP, *files) +
            root.archive("a.7z", ArchiveFormat.SEVEN_ZIP, *files) +
            root.archive("a.tar", ArchiveFormat.TAR, *files) +
            root.archive("a.bz2", ArchiveFormat.BZIP2, files[1]) +
            root.archive("a.xz", ArchiveFormat.XZ, files[1])
    }

    /** Most damage is where the archive says what is in it: at its start and its end. */
    private fun ByteArray.damaged(chance: Random): ByteArray {
        val bad = if (chance.nextInt(6) == 0) copyOf(chance.nextInt(size)) else copyOf()
        repeat(chance.nextInt(1, 6)) {
            if (bad.isEmpty()) return bad
            val near = chance.nextInt(minOf(bad.size, 200))
            val at = listOf(near, bad.size - 1 - near, chance.nextInt(bad.size)).random(chance)
            bad[at] = listOf(0, -1, 127, -128, chance.nextInt()).random(chance).toByte()
        }
        return bad
    }

    @Test
    fun `whatever is broken in an archive, it only becomes a message`() {
        val chance = Random(26)
        val extractor = Extractor(archives, Halves(root.resolve("halves")))
        val target = root.resolve("out/deep")
        good().forEach { file ->
            val whole = file.readBytes()
            repeat(60) {
                file.writeBytes(whole.damaged(chance))
                try {
                    val contents = archives.open(file, PASSWORD)
                    extractor.extract(Order(contents, contents.entries, target, PASSWORD), Calm)
                } catch (_: Problem) {
                    // why: that is the message
                }
                target.deleteRecursively()
            }
        }
        val out = root.resolve("out").list().orEmpty()
        assertTrue(out.joinToString(), out.isEmpty())
    }
}
