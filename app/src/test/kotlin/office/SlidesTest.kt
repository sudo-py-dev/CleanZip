package com.cleanfolder.app.office

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import com.cleanfolder.app.pdf.Edge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SlidesTest {
    private fun open(name: String) = OfficeSamples.open(name).let { it to it.office as Show }

    private fun pdf(name: String) = open(name).let { (file, show) -> SlidesPdf(file, show) }

    private fun Slide.say() =
        things.mapNotNull { it.writing }.flatMap { it.lines }.map { line ->
            line.mark.orEmpty() +
                line.bits.joinToString("") { it.text }
        }

    @Test
    fun `a PPTX gives its slides with words, marks and places`() {
        val (_, show) = open("show.pptx")
        assertEquals(4, show.count)
        assertEquals(960f, show.width, 1f)
        assertEquals(listOf("Trip to the north", "Three days in spring"), show.slide(0).say())
        assertEquals(0xFFE8EEFC.toInt(), (show.slide(0).back as Fill.Plain).color)
        val second = show.slide(1)
        assertEquals(
            listOf("What to take", "•Water", "•Hats", "–Against the sun", "•שמן לדרך", "Do not forget"),
            second.say(),
        )
        val arrow = second.things.last()
        assertEquals("rightArrow", arrow.look.form)
        assertEquals(15f, arrow.look.turn)
        assertEquals(0xFFFFB81C.toInt(), (arrow.look.fill as Fill.Plain).color)
    }

    @Test
    fun `charts and tables are there`() {
        listOf("show.pptx", "show.odp").forEach { name ->
            val things = open(name).second.slide(2).things
            val chart = things.firstNotNullOf { it.chart }
            assertEquals(name, Chart.Kind.COLUMNS, chart.kind)
            assertEquals(name, listOf("Hotel", "Food", "Fuel"), chart.names)
            assertEquals(name, listOf("2026", "2027"), chart.rows.map { it.name })
            assertEquals(name, listOf<Float?>(480f, 200f, 210f), chart.rows[1].values)
            val table = things.firstNotNullOf { it.table }
            assertEquals(name, 3, table.rows.size)
            assertEquals(name, 2, table.widths.size)
            val pie =
                open(name)
                    .second
                    .slide(3)
                    .things
                    .firstNotNullOf { it.chart }
            assertEquals(name, Chart.Kind.PIE, pie.kind)
            assertEquals(
                name,
                3,
                pie.rows
                    .first()
                    .colors
                    .toSet()
                    .size,
            )
        }
    }

    @Test
    fun `an ODP says the same as the PPTX`() {
        val (one, other) = open("show.pptx").second to open("show.odp").second
        (0 until one.count).forEach { at -> assertEquals("slide $at", one.slide(at).say(), other.slide(at).say()) }
        assertEquals(
            "rightArrow",
            other
                .slide(1)
                .things
                .last()
                .look.form,
        )
        assertEquals(
            15f,
            other
                .slide(1)
                .things
                .last()
                .look.turn,
            0.1f,
        )
    }

    @Test
    fun `each slide is drawn`() {
        listOf("show.pptx", "show.odp", "show.ppt").forEach { name ->
            val pdf = pdf(name)
            repeat(pdf.pages) { page ->
                val size = pdf.size(page)
                val picture = Bitmap.createBitmap(size.width.toInt(), size.height.toInt(), Bitmap.Config.ARGB_8888)
                pdf.draw(page, picture, 1f, Offset.Zero)
                val dots =
                    IntArray(picture.width * picture.height).also {
                        picture.getPixels(it, 0, picture.width, 0, 0, picture.width, picture.height)
                    }
                assertTrue("$name $page", dots.toSet().size > 2)
                val file =
                    File(
                        System.getProperty("pictures"),
                        "SLIDES/$name-$page.png",
                    ).also { it.parentFile?.mkdirs() }
                file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    @Test
    fun `a word is found where it stands, and chosen there`() {
        val pdf = pdf("show.pptx")
        val place = pdf.find(1, "hats").single().single()
        assertTrue(place.top > 126f && place.width > 20f)
        val edge = Edge(place.center)
        assertEquals("Hats", pdf.choose(1, edge, edge)?.text)
        val far = pdf.find(1, "forget").single().single()
        val more = pdf.choose(1, Edge(place.centerLeft), Edge(far.centerRight))
        assertEquals("Hats\nAgainst the sun\nשמן לדרך\nDo not forget", more?.text)
        assertEquals(4, more?.areas?.size)
        // It goes on from one of its ends
        assertEquals("Hats", pdf.choose(1, more?.from ?: return, Edge(place.centerRight))?.text)
        assertNull(pdf.choose(1, Edge(Offset(5f, 530f)), Edge(Offset(5f, 530f))))
    }

    @Test
    fun `a link leads out`() {
        val link = pdf("show.pptx").links(3).single()
        assertEquals("https://example.com/trip", link.address)
        assertNotEquals(0f, link.areas.single().width)
    }

    @Test
    fun `an old PPT gives all words of each slide`() {
        val (_, show) = open("show.ppt")
        assertTrue(show.isBare)
        assertEquals(listOf("Trip to the north", "Three days in spring"), show.slide(0).say())
        assertEquals("שמן לדרך", show.slide(1).say()[4])
    }

    @Test
    fun `a line of numbers ends at a round one`() {
        assertEquals(100f, ChartAxes.stepFor(480f))
        assertEquals(0.2f, ChartAxes.stepFor(0.9f), 0.001f)
        assertEquals(1f, ChartAxes.stepFor(0f))
    }
}
