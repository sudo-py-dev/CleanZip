package com.cleanzip.app.folders

import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class InOrderTest {
    private val items = listOf("Trip", "Work", "a.zip", "Trip.zip").map { Item(File("/p", it), Kind.of(it), 1) }

    private fun order(fresh: Fresh?) = inOrder(items, DeskState(File("/p"), items, fresh = fresh)).map { it.file.name }

    @Test
    fun `the new folder stands above its archive`() {
        val fresh = Fresh(listOf(File("/p/Trip")), File("/p/Trip.zip"))
        assertEquals(listOf("Work", "a.zip", "Trip", "Trip.zip"), order(fresh))
    }

    @Test
    fun `extracted to another place, the list stays as it was`() {
        assertEquals(items.map { it.file.name }, order(null))
        assertEquals(items.map { it.file.name }, order(Fresh(listOf(File("/q/Trip")), File("/p/Trip.zip"))))
    }
}
