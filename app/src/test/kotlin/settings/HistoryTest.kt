package com.cleanzip.app.settings

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class HistoryTest {
    private val saved = RuntimeEnvironment.getApplication().getSharedPreferences("history", Context.MODE_PRIVATE)

    @Test
    fun `the newest is first, nothing twice, and only the last ones`() {
        val history = History(saved)
        repeat(30) { history.add(File("/a/$it, b")) }
        history.add(File("/a/20, b"))
        val places = History(saved).places.value
        assertEquals(20, places.size)
        assertEquals(listOf("20, b", "29, b"), places.take(2).map { it.name })
    }

    @Test
    fun `it can be cleared`() {
        History(saved).add(File("/a"))
        History(saved).clear()
        assertEquals(emptyList<File>(), History(saved).places.value)
        assertNull(History(saved).last)
    }
}
