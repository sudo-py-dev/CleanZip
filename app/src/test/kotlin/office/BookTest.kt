package com.cleanfolder.app.office

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BookTest {
    private fun book(name: String) = OfficeSamples.open(name).office as Book

    private val names = listOf("budget.xlsx", "budget.ods", "budget.xls")

    @Test
    fun `numbers, money and dates look as in Excel`() =
        names.forEach { name ->
            val rows =
                book(name)
                    .sheets
                    .first()
                    .text(Area(0, 0, 3, 4))
                    .lines()
            assertEquals(name, "Hotel\t15/01/2027\t1,234.50 ₪\t25%\tTRUE", rows[1])
            assertEquals(name, "שמן\t31/03/2027\t-12.25 ₪\t100%\tTRUE", rows[3])
        }

    @Test
    fun `sheets, colors and merged cells are the same in all three`() =
        names.forEach { name ->
            val sheets = book(name).sheets
            assertEquals(name, listOf("Budget", "Many", "עברית"), sheets.map { it.name })
            val (budget, many, hebrew) = sheets
            val head = budget.at(0, 0)?.look
            assertEquals(name, true, head?.isBold)
            assertEquals(name, 0xFFFFFFFF.toInt(), head?.color)
            assertEquals(name, 0xFF0B3DB8.toInt(), head?.back)
            assertEquals(name, listOf(Area(5, 0, 5, 2)), budget.shape.merged)
            assertEquals(name, Side.CENTER, budget.at(5, 0)?.look?.side)
            assertEquals(name, "One\nbelow the other", budget.at(6, 0)?.text)
            assertEquals(name, true, budget.at(6, 0)?.look?.wraps)
            assertEquals(name, true, budget.at(1, 2)?.isNumber)
            assertEquals(name, 131f, budget.shape.widths.getValue(0), 3f)
            assertEquals(name, 300 to 30, many.rows to many.columns)
            assertEquals(name, "9000", many.at(299, 29)?.text)
            assertTrue(name, hebrew.shape.isRtl)
        }

    @Test
    fun `what stays still in the file stays still here`() {
        val shape = book("budget.xlsx").sheets.first().shape
        assertEquals(1 to 1, shape.stillRows to shape.stillColumns)
        val settings =
            """<s><config-item-map-entry name="A"><config-item name="VerticalSplitMode">2</config-item>
            <config-item name="VerticalSplitPosition">3</config-item><config-item name="HorizontalSplitMode">1</config-item>
            <config-item name="HorizontalSplitPosition">900</config-item></config-item-map-entry></s>"""
        val still = OdfStill(Tag.read(settings.byteInputStream()))
        assertEquals(3 to 0, still.of("A", "Vertical") to still.of("A", "Horizontal"))
        assertEquals(0, still.of("B", "Vertical"))
    }

    @Test
    fun `places have names`() {
        assertEquals(Area(1, 1, 4, 3), Area.of("B2:D5"))
        assertEquals(Area(0, 26), Area.of("AA1"))
        assertEquals(Area(0, 0, 2, 2), Area.of("C3:A1"))
        assertNull(Area.of("bad"))
        assertEquals(listOf("A", "Z", "AA", "BL"), listOf(0, 25, 26, 63).map(Area::letters))
        assertEquals("C3", Area.name(2, 2))
    }

    @Test
    fun `more than a phone can hold is cut, and says so`() {
        val maker = GridMaker()
        repeat(400_100) { maker.add(it / 100, it % 100, GridCell("a")) }
        assertTrue(maker.isCut)
        val color = GridMaker().also { it.add(5, 99_999, GridCell("", CellLook(back = 1))) }
        assertEquals(false, color.isCut)
    }

    private fun looks(
        code: String,
        raw: String,
    ) = NumberLook(code).format(raw)

    @Test
    fun `each way to write a number`() =
        listOf(
            Triple("#,##0.00", "1234567.891", "1,234,567.89"),
            Triple("#,##0", "999.5", "1,000"),
            Triple("0%", "0.155", "16%"),
            Triple("0.0#", "1.5", "1.5"),
            Triple("0000", "42", "0042"),
            Triple("$#,##0.00", "-5", "-$5.00"),
            Triple("#,##0;(#,##0)", "-1234", "(1,234)"),
            Triple("#,##0_);[Red](#,##0)", "-1234", "(1,234)"),
            Triple("0;-0;\"none\"", "0", "none"),
            Triple("[\$₪-40D] #,##0", "1500", "₪ 1,500"),
            Triple("#,##0,\"K\"", "12500", "13K"),
            Triple("0.00E+00", "12345", "1.23E+04"),
            Triple("0.00E+00", "0.00099999", "1.00E-03"),
            Triple("0.0", "-0.01", "0.0"),
            Triple("0.00\" kg\"", "3", "3.00 kg"),
            Triple("#", "0", ""),
            // Not understood: the plain number, and never a wrong one
            Triple("# ?/?", "0.5", "0.5"),
            Triple("000-0000", "5551234", "5551234"),
            Triple("[>100]0.0;0", "50", "50"),
            Triple("0.00", "abc", "abc"),
            Triple("0.00", "1E999999999", "1E+999999999"),
        ).forEach { (code, raw, wanted) -> assertEquals("$code of $raw", wanted, looks(code, raw)) }

    @Test
    fun `each way to write a date`() {
        listOf(
            Triple("dd/mm/yyyy", "45291", "31/12/2023"),
            Triple("yyyy-mm-dd hh:mm", "45291.75", "2023-12-31 18:00"),
            Triple("h:mm AM/PM", "0.5", "12:00 PM"),
            Triple("h:mm AM/PM", "0", "12:00 AM"),
            Triple("mm:ss.0", "0.000729166666", "01:03.0"),
            Triple("[h]:mm:ss", "1.5", "36:00:00"),
            Triple("d-mmm-yy", "1", "1-Jan-00"),
            Triple("d/m/yyyy", "61", "1/3/1900"),
            Triple("[\$-40D]d mmmm yyyy", "45291", "31 דצמבר 2023"),
            Triple("dddd", "45291", "Sunday"),
            Triple("yyyy-mm-dd", "-3", "-3"),
            Triple("yyyy-mm-dd", "99999999", "99999999"),
            Triple("hh:mm", "0.9999999", "00:00"),
        ).forEach { (code, raw, wanted) -> assertEquals("$code of $raw", wanted, looks(code, raw)) }
        assertEquals("1904", NumberLook("yyyy").format("0", isFrom1904 = true))
    }
}
