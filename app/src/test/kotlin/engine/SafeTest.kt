package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile

/** What is private stays private, and is never lost. */
class SafeTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("0") }
    private val download by lazy { phone.resolve("Download").apply { mkdirs() } }
    private val home by lazy { phone.resolve(Safe.FOLDER) }
    private val safe by lazy { Safe({ listOf(phone) }, Halves(folder.root.resolve("halves")), rounds = 10) }
    private val key by lazy { safe.lock.make("open sesame") }

    @Before
    fun make() {
        key
    }

    private fun file(
        way: String,
        text: String = way,
    ) = download.resolve(way).apply {
        parentFile?.mkdirs()
        writeText(text)
    }

    private fun put(vararg files: File) = safe.put(files.toList(), key, Quiet())

    private fun ways() = safe.all(key).map { it.way }.sorted()

    private fun textOf(kept: Kept): String {
        val place = folder.root.resolve("out")
        assertTrue(safe.open(kept, key, place) { true })
        return place.readText()
    }

    private class Quiet(
        private val stopsAt: Float = 2f,
    ) : Watcher {
        override var isStopped = false // why: it stops by itself

        override fun onProgress(
            part: Float,
            reached: Int,
        ) {
            if (part >= stopsAt) isStopped = true
        }

        override fun sameName(file: File) = Answer(Choice.SKIP, isForAll = true)
    }

    @Test
    fun `a file goes in, nobody can read it or its name, and it comes back as it was`() {
        val codes = file("Codes.txt", "my very secret words").apply { setLastModified(1_600_000_000_000) }
        assertEquals(1, put(codes).files)
        assertFalse(codes.exists())
        home.walk().filter { it.isFile }.forEach {
            val all = it.readBytes().toString(Charsets.ISO_8859_1)
            assertFalse("secret" in all || "Codes" in all || "Codes" in it.name || "sesame" in all)
        }
        val kept = safe.all(key).single()
        assertEquals("my very secret words", textOf(kept))
        assertEquals(listOf(codes), safe.takeOut(listOf(kept), key, Quiet()).made)
        assertEquals("my very secret words", codes.readText())
        assertEquals(1_600_000_000_000, codes.lastModified())
        assertEquals(emptyList<String>(), ways())
    }

    @Test
    fun `big files of every length around a block come back the same`() {
        val block = 1 shl 18
        listOf(0, 1, block - 1, block, block + 1, 2 * block).forEach { size ->
            val bytes = ByteArray(size) { (it * 31 % 251).toByte() }
            val file = download.resolve("$size.bin").apply { writeBytes(bytes) }
            put(file)
            safe.takeOut(safe.all(key), key, Quiet())
            assertTrue("$size", bytes.contentEquals(file.readBytes()))
        }
    }

    @Test
    fun `a folder goes in with all that is in it, and comes back`() {
        file("Contracts/House.pdf")
        file("Contracts/Old/Car.pdf")
        download.resolve("Contracts/Empty").mkdirs()
        put(download.resolve("Contracts"))
        assertFalse(download.resolve("Contracts").exists())
        assertEquals(listOf("Contracts/Empty", "Contracts/House.pdf", "Contracts/Old/Car.pdf"), ways())
        safe.takeOut(safe.all(key), key, Quiet())
        assertEquals("Contracts/Old/Car.pdf", download.resolve("Contracts/Old/Car.pdf").readText())
        assertTrue(download.resolve("Contracts/Empty").isDirectory)
    }

    @Test
    fun `two with one name both stay, inside and outside`() {
        put(file("a.txt", "one"))
        put(file("a.txt", "two"))
        assertEquals(listOf("a (2).txt", "a.txt"), ways())
        file("a.txt", "three")
        safe.takeOut(safe.all(key), key, Quiet())
        val texts = download.listFiles().orEmpty().map { it.readText() }
        assertEquals(setOf("one", "two", "three"), texts.toSet())
    }

    @Test
    fun `only the right password opens it, and another one needs no file to change`() {
        put(file("a.txt"))
        val before =
            home
                .listFiles()
                .orEmpty()
                .single { it.name.endsWith(".safe") }
                .readBytes()
        assertNull(safe.lock.open("open Sesame"))
        safe.lock.changePassword(key, "שלום 123")
        assertNull(safe.lock.open("open sesame"))
        val again = safe.lock.open("שלום 123")
        assertEquals(listOf("a.txt"), again?.let(safe::all)?.map { it.way })
        val after =
            home
                .listFiles()
                .orEmpty()
                .single { it.name.endsWith(".safe") }
                .readBytes()
        assertTrue(before.contentEquals(after))
    }

    @Test
    fun `the rescue code opens it, also when it is typed from paper`() {
        assertFalse(safe.lock.hasCode)
        val code = RescueCode.new()
        assertEquals(29, code.length)
        assertNotEquals(code, RescueCode.new())
        safe.lock.keepCode(key, code)
        assertTrue(safe.lock.hasCode)
        put(file("a.txt"))
        val typed =
            code
                .lowercase()
                .replace('-', ' ')
                .replace('0', 'o')
                .replace('1', 'l')
        assertEquals(
            1,
            safe.lock
                .openWithCode(typed)
                ?.let(safe::all)
                ?.size,
        )
        assertNull(safe.lock.openWithCode(RescueCode.new()))
        safe.lock.changePassword(key, "another one")
        assertNotNull(safe.lock.openWithCode(code))
    }

    @Test
    fun `a new app on the phone finds all of it again`() {
        put(file("a.txt"))
        val later = Safe({ listOf(phone) }, Halves(folder.root.resolve("new")))
        assertTrue(later.isMade)
        assertEquals(
            "a.txt",
            later.lock
                .open("open sesame")
                ?.let(later::all)
                ?.single()
                ?.way,
        )
    }

    @Test
    fun `a broken lock file has a second one`() {
        put(file("a.txt"))
        home.resolve("lock").writeText("broken")
        assertNotNull(safe.lock.open("open sesame"))
        home.resolve("lock").delete()
        assertTrue(safe.isMade)
        assertNotNull(safe.lock.open("open sesame"))
    }

    @Test
    fun `whoever changes, cuts or swaps something is noticed`() {
        put(file("a.txt", "x".repeat(300_000)))
        val kept = safe.all(key).single()
        val whole = kept.file.readBytes()
        listOf(3, 20, 60, whole.size / 2, whole.size - 1).forEach { at ->
            RandomAccessFile(kept.file, "rw").use {
                it.seek(at.toLong())
                it.write(whole[at].toInt() xor 1)
            }
            val result = safe.takeOut(listOf(kept), key, Quiet())
            assertEquals("$at", listOf("a.txt"), result.left)
            assertTrue(kept.file.exists())
            kept.file.writeBytes(whole)
        }
        // Exactly the last block is gone
        kept.file.writeBytes(whole.copyOf(whole.size - (300_000 - (1 shl 18)) - 16))
        assertEquals(1, safe.takeOut(listOf(kept), key, Quiet()).left.size)
        assertEquals(emptyList<String>(), download.list()?.asList())
    }

    @Test
    fun `stop leaves each file whole in one of the two places`() {
        val files = List(3) { file("$it.bin", "$it".repeat(400_000)) }
        val passed = safe.put(files, key, Quiet(stopsAt = 0.5f))
        assertTrue(passed.isStopped)
        assertEquals(1, passed.files)
        assertEquals(1, ways().size)
        assertEquals(2, files.count { it.exists() })
        assertFalse(home.list().orEmpty().any { it.endsWith(".half") })
        safe.takeOut(safe.all(key), key, Quiet(stopsAt = 0.1f))
        assertEquals(1, ways().size)
        assertEquals(2, download.list()?.size)
    }

    @Test
    fun `what was half done when the phone turned off goes, and nothing else`() {
        put(file("a.txt"))
        home.resolve("b.safe.half").writeText("half")
        safe.clean()
        assertEquals(listOf("a.txt"), ways())
        assertFalse(home.resolve("b.safe.half").exists())
        assertTrue(safe.isMade)
    }

    @Test
    fun `when its old place is gone it comes into Download`() {
        val card = folder.newFolder("card")
        val old = card.resolve("DCIM/a.txt").apply { parentFile?.mkdirs() }.apply { writeText("a") }
        put(old)
        card.deleteRecursively()
        assertEquals(listOf(download.resolve("a.txt")), safe.takeOut(safe.all(key), key, Quiet()).made)
    }

    @Test
    fun `the safe folder does not go into itself, and is not made twice`() {
        assertTrue(runCatching { put(phone) }.exceptionOrNull() is Problem.IntoItself)
        assertTrue(runCatching { safe.lock.make("other") }.exceptionOrNull() is Problem)
        assertNotNull(safe.lock.open("open sesame"))
    }
}
