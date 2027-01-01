package com.cleanfolder.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortNamesTest {
    @Test
    fun `a name cannot hide its real ending`() {
        assertEquals("\u2068photogpj.apk\u2069", short("photo\u202Egpj.apk"))
    }

    private fun seen(text: String) = text.filterNot { it == '\u2068' || it == '\u2069' }

    @Test
    fun `a name that is short stays as it is`() = assertEquals("Documents.zip", seen(short("Documents.zip")))

    @Test
    fun `a long name keeps its beginning and its kind`() {
        val name = "80c90346fbc9a377e111b38f608328acdaca8cc8291f7a2c134c9c-2025-10-25-08-49-41-bd86b.zip"
        assertEquals("80c90346fbc9a377e\u2026-49-41-bd86b.zip".takeLast(14), seen(short(name)).takeLast(14))
        assertTrue(seen(short(name)).startsWith("80c90346fbc9a377e\u2026"))
        assertEquals(32, seen(short(name)).length)
    }

    @Test
    fun `a picture letter is never cut in two`() {
        (0..3).forEach { before ->
            val cut = seen(short("a".repeat(before) + "\uD83D\uDE00".repeat(30)))
            assertTrue(cut.replace("\uD83D\uDE00", "").all { it == 'a' || it == '\u2026' })
        }
    }

    @Test
    fun `each step of a way is shortened by itself`() =
        assertEquals(
            "/Phone/${"a".repeat(17)}\u2026${"a".repeat(14)}/b",
            seen(wayText(listOf("Phone", "a".repeat(60), "b"))),
        )
}
