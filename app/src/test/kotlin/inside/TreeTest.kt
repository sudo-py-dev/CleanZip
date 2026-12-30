package com.cleanzip.app.inside

import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Paths that end with / are folders. */
fun contents(
    vararg paths: String,
    size: Long = 10,
) = Contents(
    File("/phone/Download/Trip.rar"),
    paths.mapIndexed { at, path -> Entry(at, path.trimEnd('/'), path.endsWith("/"), size, null, false) },
    100,
    null,
)

class TreeTest {
    @Test
    fun `folders come first, numbers count as people do, sizes add up`() {
        val root = Tree.of(contents("b.txt", "part10.txt", "part2.txt", "z/a.txt", "z/y/c.txt"))
        assertEquals(listOf("z", "b.txt", "part2.txt", "part10.txt"), root.children.map { it.name })
        assertEquals(50L, root.size)
        assertEquals(
            listOf(3, 4),
            root.children
                .first()
                .files
                .asList(),
        )
    }

    @Test
    fun `empty folders are there too`() {
        val root = Tree.of(contents("a/", "a/b/", "c.txt"))
        assertEquals("a", root.children.first().name)
        assertEquals(
            "a/b",
            root.children
                .first()
                .children
                .single()
                .path,
        )
        assertEquals(1f, root.children.first().partDone(0))
    }

    @Test
    fun `one folder alone is opened at once`() {
        assertEquals("Trip", Tree.startOf(Tree.of(contents("Trip/a.txt", "Trip/b.txt"))).name)
        assertEquals("", Tree.startOf(Tree.of(contents("Trip/a.txt", "b.txt"))).name)
        assertEquals("", Tree.startOf(Tree.of(contents("a.txt"))).name)
    }

    @Test
    fun `a folder is found by its path`() {
        val root = Tree.of(contents("a/b/c.txt", "ab/x.txt"))
        assertEquals("a/b", Tree.find(root, "a/b")?.path)
        assertEquals("", Tree.find(root, "")?.path)
        assertEquals(null, Tree.find(root, "a/nothing"))
    }

    @Test
    fun `two files with one name are both there`() {
        assertEquals(2, Tree.of(contents("a.txt", "a.txt")).children.size)
        assertEquals(2, Tree.of(contents("a", "a/b.txt")).children.size)
    }

    @Test
    fun `how much of a folder is out`() {
        val folder = Tree.of(contents("a/1", "b", "a/2", "a/3", "a/4")).children.first()
        assertEquals(listOf(0f, 0.25f, 0.25f, 0.5f, 1f), listOf(0, 1, 2, 3, 5).map(folder::partDone))
    }

    @Test
    fun `a huge archive is read quickly`() {
        val paths = Array(100_000) { "folder${it % 300}/deep${it % 7}/file$it.txt" }
        val all = contents(*paths)
        val start = System.nanoTime()
        assertEquals(300, Tree.of(all).children.size)
        val ms = (System.nanoTime() - start) / 1_000_000
        assertTrue("$ms ms", ms < 5_000)
    }
}
