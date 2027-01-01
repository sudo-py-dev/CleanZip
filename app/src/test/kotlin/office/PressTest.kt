package com.cleanfolder.app.office

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.createBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** What comes out of the printer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PressTest {
    private fun Press.page(
        page: Int,
        name: String,
    ): Bitmap {
        val picture = createBitmap(WIDE.toInt(), HIGH.toInt()).apply { eraseColor(Color.WHITE) }
        draw(page, Canvas(picture))
        val file = File(System.getProperty("pictures"), "PRESS/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return picture
    }

    /** From the first line with something on it to the last. */
    private fun Bitmap.filled(): IntRange {
        val rows = (0 until height).filter { y -> (0 until width step 2).any { getPixel(it, y) != Color.WHITE } }
        return rows.first()..rows.last()
    }

    private fun story(vararg parts: Part) = StoryPress(Story(parts.toList()), OfficePictures(Shots.NONE))

    private fun line(
        text: String,
        level: Int = 0,
    ) = Part.Line(listOf(Bit(text)), level)

    @Test
    fun `a text goes on paper with its pictures and tables`() {
        val open = OfficeSamples.open("trip.docx")
        val press = StoryPress(open.office as Story, OfficePictures(open.shots))
        val count = press.lay(WIDE, HIGH)
        assertTrue("$count", count in 1..3)
        repeat(count) { press.page(it, "word-$it").filled() }
    }

    @Test
    fun `a long text gets more pages, and nothing stands outside of them`() {
        val words = "All of these words go on paper, and each line of them is there once. ".repeat(8)
        val press = story(*Array(60) { line("$it. $words") })
        val count = press.lay(WIDE, HIGH)
        assertTrue("$count", count > 5)
        listOf(0, count / 2).forEach { at ->
            val rows = press.page(at, "long-$at").filled()
            assertTrue("$rows", rows.first > 40 && rows.last < HIGH - 40)
        }
        assertTrue(press.lay(WIDE / 2, HIGH / 2) > count)
    }

    @Test
    fun `a heading never stands alone at the end of a page`() {
        (30..60).forEach { lines ->
            val press = story(*Array(lines) { line("word") }, line("Heading", 1), line("below it"))
            val before = story(*Array(lines) { line("word") }).lay(WIDE, HIGH)
            val count = press.lay(WIDE, HIGH)
            if (count > before) {
                val rows = press.page(count - 1, "heading").filled()
                assertTrue("$lines lines: $rows", rows.last - rows.first > 25)
            }
        }
    }

    @Test
    fun `a line of a table that is higher than the paper still fits on it`() {
        val cell = Cell(List(120) { line("$it") })
        val press = story(Part.Table(listOf(listOf(cell)), listOf(1f)))
        press.lay(WIDE, HIGH)
        val rows = press.page(0, "high").filled()
        assertTrue("$rows", rows.last < HIGH - 40)
    }

    @Test
    fun `a sheet is as wide as the paper, and a very wide one goes on beside`() {
        val (budget, many) = (OfficeSamples.open("budget.xlsx").office as Book).sheets
        val press = GridPress(budget)
        assertEquals(1, press.lay(WIDE, HIGH))
        press.page(0, "excel").filled()
        val big = GridPress(many)
        val count = big.lay(WIDE, HIGH)
        assertTrue("$count", count > 2)
        big.page(0, "excel-many").filled()
        assertEquals(1, GridPress(Grid("Empty", emptyMap(), GridShape(), false)).lay(WIDE, HIGH))
    }

    @Test
    fun `each slide is one page`() {
        val open = OfficeSamples.open("show.pptx")
        val show = open.office as Show
        val press = SlidePress(SlidesPdf(open, show))
        assertEquals(show.count, press.lay(WIDE, HIGH))
        press.page(0, "slide").filled()
    }

    private companion object {
        const val WIDE = 595f
        const val HIGH = 842f
    }
}
