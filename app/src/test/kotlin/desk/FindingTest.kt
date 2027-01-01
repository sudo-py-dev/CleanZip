package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Group
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FindingTest {
    @get:Rule val folder = TemporaryFolder()
    private val finding by lazy {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        Finding(Folders { listOf(folder.root) }, scope, Dispatchers.IO)
    }

    private fun done() =
        runBlocking {
            withTimeout(10_000) { finding.state.first { it?.isBusy == false } }
        }.let(::checkNotNull)

    private fun Found.names() = items.map { it.file.name }

    @Test
    fun `only the last word counts, and no old answer stays`() {
        val here = folder.newFolder("here")
        here.resolve("one.zip").writeText("x")
        here.resolve("two.zip").writeText("x")
        folder.root.resolve("two b.zip").writeText("x")
        finding.begin(here)
        "one".indices.forEach { finding.type("one".take(it + 1)) }
        assertEquals(listOf("one.zip"), done().names())
        finding.type("two")
        assertEquals(listOf("two.zip"), done().names())
        finding.everywhere(true)
        assertEquals(setOf("two.zip", "two b.zip"), done().names().toSet())
        finding.type("three")
        assertEquals(emptyList<String>(), done().names())
        finding.type(" ")
        assertFalse(done().isBusy)
    }

    @Test
    fun `only the chosen kind is found, and all of them again`() {
        folder.newFolder("sun")
        listOf("sun.jpg", "sun.pdf", "sun.zip").forEach { folder.root.resolve(it).writeText("x") }
        finding.begin(null)
        finding.only(Group.PICTURES)
        finding.type("sun")
        assertEquals(listOf("sun.jpg"), done().names())
        finding.only(Group.DOCUMENTS)
        assertEquals(listOf("sun.pdf"), done().names())
        finding.only(null)
        assertEquals(setOf("sun", "sun.jpg", "sun.pdf", "sun.zip"), done().names().toSet())
    }

    @Test
    fun `leaving in the middle ends it`() {
        folder.root.resolve("one.zip").writeText("x")
        finding.begin(folder.root)
        finding.type("one")
        finding.leave()
        assertNull(finding.state.value)
        Thread.sleep(400)
        assertNull(finding.state.value)
    }

    @Test
    fun `more than the most is said`() {
        repeat(501) { folder.root.resolve("a$it").writeText("") }
        finding.begin(null)
        finding.type("a")
        val found = done()
        assertEquals(500, found.items.size)
        assertTrue(found.hasMore)
    }
}
