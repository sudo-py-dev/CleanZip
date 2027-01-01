package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files

class RemoverTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root

    private fun watcher(stopAt: Float = 2f) =
        object : Progress {
            override var isStopped = false // why: the test presses Stop

            override fun onProgress(
                part: Float,
                reached: Int,
            ) {
                if (part >= stopAt) isStopped = true
            }
        }

    @Test
    fun `a folder goes with all that is in it, and nothing beside it`() {
        root.resolve("Work/Deep").mkdirs()
        listOf("Work/a", "Work/.b", "Work/Deep/c", "stays").forEach { root.resolve(it).writeText("x") }
        val removed = Remover().remove(listOf(root.resolve("Work")), watcher())
        assertEquals(3, removed.files)
        assertEquals(emptyList<String>(), removed.left)
        assertEquals(listOf("stays"), root.list()?.asList())
    }

    @Test
    fun `a link goes, and what it leads to stays`() {
        root.resolve("Photos").mkdir()
        root.resolve("Photos/a.jpg").writeText("x")
        root.resolve("Work").mkdir()
        Files.createSymbolicLink(root.resolve("Work/link").toPath(), root.resolve("Photos").toPath())
        Remover().remove(listOf(root.resolve("Work")), watcher())
        assertFalse(root.resolve("Work").exists())
        assertTrue(root.resolve("Photos/a.jpg").exists())
    }

    @Test
    fun `what is gone already is told, and Stop keeps the rest`() {
        val files = List(4) { root.resolve("$it").apply { writeText("x") } }
        assertEquals(listOf("no"), Remover().remove(listOf(root.resolve("no")), watcher()).left)
        val removed = Remover().remove(files, watcher(stopAt = 0.5f))
        assertTrue(removed.isStopped)
        assertEquals(2, removed.files)
        assertEquals(2, root.list()?.size)
    }
}
