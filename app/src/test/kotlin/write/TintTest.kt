package com.cleanfolder.app.write

import com.cleanfolder.app.files.TextKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The colors of a text that a machine reads. */
class TintTest {
    private fun pieces(
        text: String,
        kind: TextKind,
    ) = tint(text, kind).map { text.substring(it.from, it.to) to it.ink }

    @Test
    fun code() =
        assertEquals(
            listOf(
                "/* a\nb */" to Ink.REMARK,
                "val" to Ink.WORD,
                "\"//\\\"\"" to Ink.STRING,
                "42" to Ink.NUMBER,
                "// it's" to Ink.REMARK,
                "null" to Ink.WORD,
            ),
            pieces("/* a\nb */ val x = \"//\\\"\" + 42 // it's\nnull", TextKind.CODE),
        )

    @Test
    fun `names in JSON and in settings`() {
        val data = listOf("\"a\"" to Ink.WORD, "1.5" to Ink.NUMBER, "\"b\"" to Ink.WORD, "\"c\"" to Ink.STRING)
        assertEquals(data, pieces("{\"a\": 1.5, \"b\" : \"c\"}", TextKind.DATA))
        val choices = listOf("on" to Ink.WORD, "# why" to Ink.REMARK, "url" to Ink.WORD)
        assertEquals(choices, pieces("- on: x # why\nurl = http://a#b", TextKind.CHOICES))
    }

    @Test
    fun markup() =
        assertEquals(
            listOf(
                "<a" to Ink.WORD,
                "\"x\"" to Ink.STRING,
                ">" to Ink.WORD,
                "<!-- > -->" to Ink.REMARK,
                "</a" to Ink.WORD,
            ),
            pieces("<a href=\"x\">t<!-- > --></a", TextKind.WEB),
        )

    @Test
    fun `a long text takes no long time, and every piece is in its place`() {
        val text = "val a = \"b\" // c 'd' <e x=\"1\"> # f\n".repeat(8_000)
        TextKind.entries.forEach { kind ->
            val all = tint(text, kind)
            assertNull("$kind", all.zipWithNext().find { (one, next) -> one.to > next.from })
            assertNull(all.find { it.from >= it.to || it.to > text.length })
        }
    }

    @Test
    fun `an open end is no mistake`() =
        listOf("\"", "/*", "'\\", "`", "<!--", "<a x=\"", "\"\"\"", "#").forEach { text ->
            TextKind.entries.forEach { tint(text, it) }
        }

    @Test
    fun `the name says the kind`() {
        assertEquals(TextKind.MARKDOWN, TextKind.of("README.MD"))
        assertEquals(TextKind.CHOICES, TextKind.of(".env"))
        assertNull(TextKind.of("a.jpg"))
        assertNull(TextKind.of("LICENSE"))
    }
}
