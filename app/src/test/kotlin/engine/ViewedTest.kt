package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ViewedTest {
    @get:Rule val folder = TemporaryFolder()
    private val archives by lazy { Archives(folder.root.resolve("inner")) }
    private val home by lazy { folder.root.resolve("viewed") }
    private var time = System.currentTimeMillis() // why: the test lets a day pass
    private val viewed by lazy { Viewed(home, archives, Halves(folder.root.resolve("halves"))) { time } }

    private class Going(
        override val isStopped: Boolean = false,
    ) : Progress {
        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit
    }

    private fun take(
        archive: File,
        path: String,
        password: String? = null,
        isStopped: Boolean = false,
    ): File? {
        val contents = archives.open(archive, password)
        return viewed.take(contents, contents.files.first { it.path == path }, password, Going(isStopped))
    }

    @Test
    fun `only the one file comes out, into the private place`() {
        val zip = folder.root.zip("a.zip", "b/c.txt" to "hello".toByteArray(), "d.txt" to ByteArray(3))
        val taken = take(zip, "b/c.txt")
        assertEquals("hello", taken?.readText())
        assertEquals("c.txt", taken?.name)
        assertEquals(1, home.walk().count { it.isFile })
        assertTrue(taken != null && viewed.isIn(taken))
        assertEquals(taken, take(zip, "b/c.txt"))
    }

    @Test
    fun `a name that wants out of the folder is refused`() {
        val zip = folder.root.zip("a.zip", "../../evil.txt" to ByteArray(3))
        assertThrows(Problem.CannotRead::class.java) { take(zip, "../../evil.txt") }
        assertFalse(folder.root.walk().any { it.name == "evil.txt" })
    }

    @Test
    fun `a locked file needs its password, and nothing stays without it`() {
        val rar = folder.root.sample("rar5-hidden.rar")
        val contents = archives.open(rar, PASSWORD)
        val entry = contents.files.first()
        assertThrows(Problem.NeedsPassword::class.java) { viewed.take(contents, entry, null, Going()) }
        assertEquals(0, home.walk().count { it.isFile })
        assertNotNull(viewed.take(contents, entry, PASSWORD, Going()))
    }

    @Test
    fun `stopped, and nothing is left`() {
        assertNull(take(folder.root.zip("a.zip", "a.txt" to ByteArray(9)), "a.txt", isStopped = true))
        assertEquals(0, home.walk().count { it.isFile })
    }

    @Test
    fun `it stays for a day, because the other app can still read it`() {
        val taken = take(folder.root.zip("a.zip", "a.txt" to ByteArray(9)), "a.txt")
        viewed.clean()
        assertTrue(taken?.exists() == true)
        time += 25 * 60 * 60 * 1_000L
        viewed.clean()
        assertFalse(taken?.exists() == true)
    }
}
