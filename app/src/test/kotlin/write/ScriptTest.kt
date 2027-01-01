package com.cleanfolder.app.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** A text while a person writes in it. */
class ScriptTest {
    private fun Script.type(word: String) =
        word.forEach { typed(selection.from, 0, it.toString(), Span(selection.from + 1)) }

    private fun pressed(
        text: String,
        from: Int,
        to: Int,
        vararg signs: Sign,
    ) = Script(text)
        .apply {
            selection = Span(from, to)
            signs.forEach { press(it) }
        }.let { it.text to it.selection }

    @Test
    fun `undo takes back a word, not a letter`() {
        val script = Script("")
        script.type("one two")
        script.undo()
        assertEquals("one ", script.text)
        script.undo()
        assertEquals("", script.text)
        assertFalse(script.canUndo)
        script.redo()
        script.redo()
        assertEquals("one two", script.text)
        assertFalse(script.canRedo)
    }

    @Test
    fun `it is changed until it is as in the file again`() {
        val script = Script("abc")
        assertFalse(script.isChanged)
        script.typed(3, 0, "d", Span(4))
        assertTrue(script.isChanged)
        script.typed(3, 1, "", Span(3))
        assertFalse(script.isChanged)
        script.typed(3, 0, "d", Span(4))
        script.saved("abcd")
        assertFalse(script.isChanged)
        script.undo()
        assertTrue(script.isChanged)
    }

    @Test
    fun `after any edits undo leads to the start, and redo to the end`() {
        val random = Random(7)
        val script = Script("line one\nline two 😀\n")
        val start = script.text
        repeat(400) {
            val at = random.nextInt(script.length + 1)
            val count = random.nextInt(minOf(4, script.length - at + 1))
            val new = listOf("", "x", "\n", "word ", "שלום")[random.nextInt(5)]
            script.typed(at, count, new, Span(at + new.length))
            if (random.nextInt(9) == 0) script.press(Sign.entries.random(random))
        }
        val end = script.text
        while (script.canUndo) script.undo()
        assertEquals(start, script.text)
        while (script.canRedo) script.redo()
        assertEquals(end, script.text)
    }

    @Test
    fun `lines are found by their place`() {
        val script = Script("a\nbc\n\nd")
        assertEquals(listOf(0, 0, 1, 1, 1, 2, 3, 3), (0..7).map(script::lineAt))
        script.typed(0, 0, "\n", Span(1))
        assertEquals(5, script.lineStarts.size)
    }

    @Test
    fun `signs go around what is selected, and away again`() {
        assertEquals("a **b** c" to Span(4, 5), pressed("a b c", 2, 3, Sign.BOLD))
        assertEquals("a b c" to Span(2, 3), pressed("a b c", 2, 3, Sign.BOLD, Sign.BOLD))
        assertEquals("***b***" to Span(3, 4), pressed("b", 0, 1, Sign.BOLD, Sign.ITALIC))
        assertEquals("**b**" to Span(2, 3), pressed("b", 0, 1, Sign.BOLD, Sign.ITALIC, Sign.ITALIC))
        assertEquals("f(x)" to Span(2, 3), pressed("fx", 1, 2, Sign.ROUND))
        assertEquals("[a]()" to Span(4), pressed("a", 0, 1, Sign.LINK))
        assertEquals("[]()" to Span(1), pressed("", 0, 0, Sign.LINK))
        assertEquals("a;" to Span(2), pressed("a", 1, 1, Sign.END))
    }

    @Test
    fun `signs of a line go to its start, whatever is selected in it`() {
        assertEquals("a\n# bc" to Span(5), pressed("a\nbc", 3, 3, Sign.HEADING))
        assertEquals("bc", pressed("bc", 1, 1, Sign.HEADING, Sign.HEADING, Sign.HEADING, Sign.HEADING).first)
        assertEquals("- a\n- b", pressed("a\nb", 0, 3, Sign.BULLET).first)
        assertEquals("a\nb", pressed("a\nb", 0, 3, Sign.BULLET, Sign.BULLET).first)
        assertEquals("  - [ ] a", pressed("  - a", 4, 4, Sign.BOX).first)
        assertEquals("- a", pressed("- [x] a", 6, 6, Sign.BULLET).first)
    }

    @Test
    fun `a tab is what the file has`() {
        assertEquals("    a", pressed("a", 0, 0, Sign.TAB).first)
        assertEquals("a\n\tb\t", pressed("a\n\tb", 4, 4, Sign.TAB).first)
    }

    @Test
    fun `a box is ticked and cleared`() {
        val script = Script("x\n- [ ] a\n- [x] b")
        script.tick(1)
        script.tick(2)
        script.tick(0)
        script.tick(9)
        assertEquals("x\n- [x] a\n- [ ] b", script.text)
    }

    @Test
    fun `a word is found in big and small letters`() {
        assertEquals(listOf(0, 4), findAll("Ab, aB", "ab"))
        assertEquals(listOf(0, 2), findAll("aaaa", "aa"))
        assertEquals(emptyList<Int>(), findAll("a", ""))
        assertEquals(MOST_FOUND, findAll("a".repeat(MOST_FOUND * 2), "a").size)
    }
}
