package com.cleanfolder.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FinderTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("0") }
    private val card by lazy { folder.newFolder("1A2B") }
    private val folders by lazy { Folders { listOf(phone, card) } }

    private fun names(
        text: String,
        everywhere: Boolean = false,
        most: Int = 100,
    ) = folders.find(phone.takeIf { !everywhere }, Wanted(text), most, { false }) {}.map { it.file.name }

    @Test
    fun `all words fit in any order, in small and capital letters, however they are written`() {
        assertTrue(Wanted("TRIP  beach").fits("Beach trip.zip"))
        assertFalse(Wanted("trip sea").fits("Beach trip.zip"))
        assertTrue(Wanted("cafe\u0301").fits("Caf\u00E9.txt"))
        assertTrue(Wanted("טיול").fits("הטיול שלי.rar"))
        assertTrue(Wanted("  ").isEmpty)
    }

    @Test
    fun `the nearest come first, hidden ones never, and all storages are searched`() {
        phone.resolve("a/b/trip").mkdirs()
        phone.resolve("a/b/trip/trip 3.jpg").writeText("x")
        phone.resolve("trip 1.zip").writeText("x")
        phone.resolve(".trash").mkdir()
        phone.resolve(".trash/trip 9.zip").writeText("x")
        card.resolve("Trip 2.zip").writeText("x")
        assertEquals(listOf("trip 1.zip", "trip", "trip 3.jpg"), names("trip"))
        assertEquals(setOf("trip 1.zip", "trip", "trip 3.jpg", "Trip 2.zip"), names("trip", true).toSet())
        assertEquals(emptyList<String>(), names("0", everywhere = true)) // the name of the storage itself
    }

    @Test
    fun `one more than the limit tells that there is more`() {
        repeat(5) { phone.resolve("a$it").writeText("x") }
        assertEquals(4, names("a", most = 3).size)
        assertEquals(5, names("a", most = 5).size)
    }

    @Test
    fun `it stops, and tells each step`() {
        phone.resolve("a/a/a").mkdirs()
        val steps = mutableListOf<Int>()
        folders.find(phone, Wanted("a"), 100, { steps.size == 2 }) { steps += it.size }
        assertEquals(listOf(1, 2), steps)
    }

    @Test
    fun `each word is marked wherever it stands`() {
        assertEquals(listOf(0..2, 8..10, 4..6), Wanted("sun sea").placesIn("Sun sea SUN.jpg"))
        assertEquals(emptyList<IntRange>(), Wanted("").placesIn("Sun.jpg"))
    }
}
