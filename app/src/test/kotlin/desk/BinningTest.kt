package com.cleanfolder.app.desk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bin as a person uses it. */
class BinningTest : OnDesk() {
    private fun bin(test: (InBin) -> Boolean) = runBlocking { withTimeout(20_000) { desk.binning.state.first(test) } }

    private fun delete(vararg names: String) {
        val files = names.map { name -> download.resolve(name).apply { writeText(name) } }
        desk.go(download)
        until { state -> files.all { file -> state.items.orEmpty().any { it.file == file } } }
        desk.compressing.begin()
        files.forEach(desk.compressing::turn)
        desk.picking.delete()
        val question = until { it.question != null }.question as Question.Delete
        assertFalse(question.isForGood)
        question.go()
        until { it.notice is Notice.Deleted }
        desk.binning.open()
        bin { it.items?.size == names.size && it.chosen.isEmpty() }
    }

    @Test
    fun `deleted files are in the bin, and the chosen one goes back`() {
        delete("a.txt", "b.txt")
        assertEquals(emptyList<String>(), download.list()?.asList())
        desk.binning.turn(bin { it.items != null }.items.orEmpty().single { it.home.name == "a.txt" })
        desk.binning.putBack()
        val put = until { it.notice is Notice.PutBack }.notice as Notice.PutBack
        assertEquals(1, put.files)
        assertEquals(listOf("a.txt"), download.list()?.asList())
        assertEquals(listOf("b.txt"), bin { it.items?.size == 1 }.items?.map { it.home.name })
    }

    @Test
    fun `in the bin it is deleted for good, after a question that says so`() {
        delete("a.txt", "b.txt")
        desk.binning.turnAll()
        desk.binning.delete()
        val question = desk.state.value.question as Question.Delete
        assertTrue(question.isForGood)
        assertEquals(2, bin { true }.items?.size)
        question.go()
        assertEquals(emptySet<Any>(), bin { it.items?.isEmpty() == true }.chosen)
    }

    @Test
    fun `everything is chosen with one touch, and nothing with the next`() {
        delete("a.txt", "b.txt")
        desk.binning.turnAll()
        assertEquals(2, bin { true }.ticked.size)
        desk.binning.turnAll()
        assertEquals(0, bin { true }.ticked.size)
    }
}
