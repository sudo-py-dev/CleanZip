package com.cleanfolder.app.office

import java.nio.ByteBuffer

/** How cells look in an XLS. Each record brings one more of a kind, and cells know them by their number. */
internal class OldLooks {
    private class Font(
        val size: Float,
        val isBold: Boolean,
        val isItalic: Boolean,
        val isUnderlined: Boolean,
        val color: Int,
    )

    private class Form(
        val font: Int,
        val number: Int,
        val stands: Int,
        val pattern: Int,
        val back: Int,
    )

    private val fonts = ArrayList<Font>()
    private val forms = ArrayList<Form>()
    private val formats = HashMap<Int, String>()
    private val numbers = HashMap<Int, NumberLook?>()
    private val looks = HashMap<Int, CellLook>()
    private val palette = BookStyles.PALETTE.map { it or OPAQUE }.toMutableList()

    fun font(data: ByteBuffer) {
        val flags = data.getShort(2).toInt()
        fonts +=
            Font(
                data.getShort(0) / TWIPS * BookStyles.DOTS,
                data.getShort(6) >= BOLD,
                flags and 2 != 0,
                data.get(10).toInt() != 0,
                data.getShort(4).toInt(),
            )
    }

    fun format(
        number: Int,
        code: String,
    ) {
        formats[number] = code
    }

    fun cell(data: ByteBuffer) {
        val fill = data.getInt(14)
        val colors = data.getShort(18).toInt()
        val (font, number) = data.getShort(0).toInt() to data.getShort(2).toInt()
        forms += Form(font, number, data.get(6).toInt(), fill ushr 26, colors and 0x7F)
    }

    fun colors(data: ByteBuffer) =
        repeat(data.getShort(0).toInt().coerceIn(0, palette.size - OWN)) {
            val (red, green, blue) = List(3) { part -> data.get(2 + it * 4 + part).toInt() and 0xFF }
            palette[OWN + it] = OPAQUE or (red shl 16) or (green shl 8) or blue
        }

    /** The fourth font has no number of its own, so nobody has the number 4. */
    private fun fontOf(number: Int) = fonts.getOrNull(if (number > 4) number - 1 else number)

    fun look(number: Int): CellLook =
        looks.getOrPut(number) {
            val form = forms.getOrNull(number) ?: return CellLook.PLAIN
            val font = fontOf(form.font)
            CellLook(
                font?.isBold ?: false,
                font?.isItalic ?: false,
                font?.isUnderlined ?: false,
                font?.size ?: CellLook.LETTERS,
                font?.color?.let(palette::getOrNull),
                if (form.pattern == FULL) palette.getOrNull(form.back) else null,
                SIDES[form.stands and 7],
                form.stands and WRAPS != 0,
            )
        }

    fun number(number: Int): NumberLook? {
        val id = forms.getOrNull(number)?.number ?: return null
        return numbers.getOrPut(id) { NumberLook.of(id, formats) }
    }

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()
        const val TWIPS = 20f
        const val BOLD = 600
        const val FULL = 1
        const val WRAPS = 8

        /** The colors before this number are the same in each file. */
        const val OWN = 8
        val SIDES = mapOf(1 to Side.START, 2 to Side.CENTER, 3 to Side.END, 6 to Side.CENTER)
    }
}
