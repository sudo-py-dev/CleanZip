package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import java.io.File
import kotlin.random.Random

/** Everything of the engine, in the folder of one test. */
class Bench(
    private val root: File,
) {
    val phone = root.resolve("phone").apply { mkdir() }
    val archives = Archives(root.resolve("inner"))
    val halves = Halves(root.resolve("halves"))
    val extractor = Extractor(archives, halves)
    val compressor = Compressor(archives, halves, cores = 4)

    val trip =
        root.resolve("Trip").apply {
            resolve("Day 2/empty").mkdirs()
            resolve("photo.jpg").writeBytes(Random(1).nextBytes(300_000))
            resolve("Day 2/\u05D9\u05D5\u05DD.txt").writeText("sea ".repeat(50_000))
            resolve("Day 2/b.txt").writeText("b".repeat(900))
            resolve("nothing.txt").writeText("")
        }

    fun make(
        format: Format,
        password: String? = null,
        hidesNames: Boolean = false,
        level: Level = Level.NORMAL,
        partSize: Long? = null,
    ): File {
        val target = phone.resolve("Trip.${format.ending}")
        val recipe = Recipe(listOf(trip), target, format, level, password, hidesNames, partSize)
        return checkNotNull(compressor.compress(recipe, Run())).files.first()
    }

    /** All files in an archive with their bytes. */
    fun inside(
        file: File,
        password: String? = null,
    ): Map<String, List<Byte>> {
        val target = root.resolve("out").apply { deleteRecursively() }
        val contents = archives.open(file, password)
        val outcome = extractor.extract(Order(contents, contents.entries, target.resolve("x"), password), Run())
        assertEquals(emptyList<String>(), outcome.broken + outcome.refused)
        return target.resolve("x").all()
    }

    fun File.all() = walk().filter { it.isFile }.associate { it.relativeTo(this).path to it.readBytes().toList() }

    fun nothingIsHalf() = assertEquals(emptyList<File>(), phone.walk().filter { Halves.isHalf(it.name) }.toList())
}

/** Stops as soon as [stopAt] is reached, and does [onStep] on the way. */
class Run(
    private val stopAt: Float = 2f,
    private val onStep: (Float) -> Unit = {},
) : Watcher {
    val parts = ArrayList<Float>()
    override val isStopped get() = synchronized(parts) { parts.lastOrNull() ?: 0f } >= stopAt

    override fun onProgress(
        part: Float,
        reached: Int,
    ) {
        synchronized(parts) { parts += part }
        onStep(part)
    }

    override fun sameName(file: File) = error("asked for a name")
}

/** Turns some bytes in the middle of what is there. */
fun File.damage(
    at: Long,
    count: Int = 20,
) = java.io.RandomAccessFile(this, "rw").use { file ->
    file.seek(at)
    val bytes = ByteArray(count).also(file::readFully)
    file.seek(at)
    file.write(ByteArray(count) { (bytes[it].toInt() xor 0x5A).toByte() })
}
