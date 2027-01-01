package com.cleanfolder.app.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.Executors
import kotlin.random.Random

class BorrowedTest {
    @get:Rule val folder = TemporaryFolder()
    private val home by lazy { folder.root.resolve("borrowed") }
    private val borrowed by lazy { Borrowed(home) }
    private val data = Random(1).nextBytes(500_000)

    private fun take(
        name: String = "a.zip",
        size: Long? = data.size.toLong(),
        isStopped: () -> Boolean = { false },
        onPart: (Float) -> Unit = {},
        open: () -> InputStream = { data.inputStream() },
    ) = borrowed.take(Lent(name, size, open), isStopped, onPart)

    @Test
    fun `it is copied whole, in small steps, each in its own folder`() {
        val steps = mutableListOf<Float>()
        val one = checkNotNull(take(onPart = { steps += it }))
        val two = checkNotNull(take())
        assertArrayEquals(data, one.readBytes())
        assertEquals("a.zip", two.name)
        assertTrue(one != two && borrowed.isIn(one.parentFile))
        assertEquals(1f, steps.last())
        assertTrue(steps.zipWithNext { a, b -> b - a }.all { it in 0f..0.3f })
    }

    @Test
    fun `a name never leaves its folder, and a wrong size does not matter`() {
        val file = checkNotNull(take("../../a.zip", size = 3))
        assertTrue(borrowed.isIn(file.parentFile))
        assertEquals(data.size.toLong(), file.length())
        assertEquals(data.size.toLong(), take(size = null)?.length())
    }

    @Test
    fun `stopped, broken, refused or too big leaves nothing`() {
        assertNull(take(isStopped = { true }))
        assertThrows(Problem.CannotRead::class.java) { take { throw SecurityException() } }
        assertThrows(Problem.CannotRead::class.java) { take { throw IOException() } }
        assertThrows(Problem.CannotRead::class.java) {
            take {
                object : InputStream() {
                    override fun read() = throw IOException()
                }
            }
        }
        assertThrows(Problem.NoSpace::class.java) { take(size = Long.MAX_VALUE) }
        assertEquals(emptyList<String>(), home.list().orEmpty().asList())
    }

    @Test
    fun `only a lent archive is removed, and what an earlier start left`() {
        val own = folder.root.resolve("own.zip").apply { writeText("mine") }
        borrowed.forget(own)
        assertTrue(own.exists())
        val lent = checkNotNull(take())
        borrowed.clean() // it was already done at the start
        assertTrue(lent.exists())
        borrowed.forget(lent)
        assertFalse(lent.exists())
        checkNotNull(take())
        Borrowed(home).clean()
        assertFalse(home.exists())
    }

    @Test
    fun `two that let go of it at the same time do not disturb each other`() {
        val home = folder.newFolder("twice")
        val both = Borrowed(home)
        val pool = Executors.newFixedThreadPool(4)
        repeat(300) { round ->
            val archive = home.resolve("$round/a.zip").apply { parentFile?.mkdirs() }.apply { writeText("x") }
            List(4) { pool.submit { both.forget(archive) } }.forEach { it.get() }
        }
        pool.shutdown()
        assertEquals(0, home.list()?.size)
    }
}
