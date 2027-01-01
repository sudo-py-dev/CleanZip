package com.cleanfolder.app.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the clean page shows of a Markdown text. */
class MarkdownTest {
    private fun List<Words>.plain() = joinToString("") { it.text }

    @Test
    fun `all blocks are known, with the line where they begin`() {
        val text =
            """
            # Trip
            One
            line

            Under
            ---
            > Bring *it*
            > all

            - a
              - [x] b
            2. c
               more
            ```kotlin
            - no list
            ```
            | A | B |
            |---|:-:|
            | 1 |
            ***
            """.trimIndent()
        val blocks = Markdown.read(text)
        assertEquals(listOf(0, 1, 4, 6, 9, 10, 11, 13, 16, 19), blocks.map { it.line })
        assertEquals("One line", (blocks[1] as Block.Lines).words.plain())
        assertEquals(2, (blocks[2] as Block.Heading).level)
        assertTrue((blocks[3] as Block.Lines).isQuote)
        val box = blocks[5] as Block.Point
        assertEquals(1 to true, box.depth to box.isTicked)
        val number = blocks[6] as Block.Point
        assertEquals("2." to "c more", number.number to number.words.plain())
        assertEquals("- no list", (blocks[7] as Block.Code).text)
        assertEquals(listOf(2, 2), (blocks[8] as Block.Table).rows.map { it.size })
        assertTrue(blocks[9] is Block.Rule)
    }

    @Test
    fun `the signs inside of a line`() {
        assertEquals(
            listOf(Words("a "), Words("b", isBold = true), Words(" "), Words("c", isItalic = true), Words(" d_e_f")),
            wordsOf("a **b** *c* d_e_f"),
        )
        assertEquals(listOf(Words("x", isBold = true, isItalic = true)), wordsOf("***x***"))
        assertEquals(listOf(Words("**no**", isCode = true)), wordsOf("`**no**`"))
        assertEquals(listOf(Words("2 * 3 * 4 ** 5 *")), wordsOf("2 \\* 3 * 4 ** 5 *"))
        assertEquals(listOf(Words("gone", isStruck = true)), wordsOf("~~gone~~"))
    }

    @Test
    fun `links say where they lead, and a picture is only its name`() {
        assertEquals(listOf(Words("[a] "), Words("b", link = "https://b.org")), wordsOf("[a] [b](https://b.org \"B\")"))
        assertEquals(
            listOf(Words("Go to "), Words("https://a.org/x", link = "https://a.org/x"), Words(".")),
            wordsOf("Go to https://a.org/x."),
        )
        assertEquals(listOf(Words("cat", isItalic = true)), wordsOf("![cat](cat.png)"))
        assertEquals(
            listOf(Words("ok", isItalic = true, link = "https://ci.org")),
            wordsOf("[![ok](b.svg)](https://ci.org)"),
        )
        assertTrue(isAddress("HTTPS://a.org"))
        assertTrue(!isAddress("javascript:alert(1)") && !isAddress("file:///a") && !isAddress("intent://x"))
    }

    @Test(timeout = 5_000)
    fun `a text full of open signs takes no longer`() {
        listOf("*", "[", "`", "![", "**a", "_a", "~~", "<", "](").forEach { wordsOf(it.repeat(5_000)) }
        Markdown.read("> ".repeat(5_000) + "\n" + "- \n".repeat(5_000) + "|-|\n".repeat(5_000))
    }
}
