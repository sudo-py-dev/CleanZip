package com.cleanfolder.app.office

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** What an XLS is made of. */
internal object OldRecords {
    class Record(
        val type: Int,
        val data: ByteBuffer,
    ) {
        fun short(at: Int) = data.getShort(at).toInt() and 0xFFFF
    }

    /** Until the end of this part. */
    fun all(
        raw: ByteBuffer,
        from: Int,
    ): Sequence<Record> =
        sequence {
            var at = from // why: one after the other
            while (at >= 0 && at + 4 <= raw.capacity()) {
                val type = raw.getShort(at).toInt() and 0xFFFF
                val size = raw.getShort(at + 2).toInt() and 0xFFFF
                if (at + 4 + size > raw.capacity() || type == END) break
                // So a record that is too short for what it says ends in a zero, not in a crash
                val data = raw.array().copyOfRange(at + 4, at + 4 + size).copyOf(size + SPARE)
                yield(Record(type, ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).also { it.limit(data.size) }))
                at += 4 + size
            }
        }

    /** A number in 30 bits, maybe a hundred times too big. */
    fun shortNumber(raw: Int): Double {
        val number =
            if (raw and 2 != 0) {
                (raw shr 2).toDouble()
            } else {
                Double.fromBits((raw.toLong() and 0xFFFFFFFCL) shl 32)
            }
        return if (raw and 1 != 0) number / 100 else number
    }

    const val SPARE = 16
    const val EXCEL_97 = 0x0600
    const val FORMULA = 0x0006
    const val END = 0x000A
    const val FROM_1904 = 0x0022
    const val LOCKED = 0x002F
    const val FONT = 0x0031
    const val GOES_ON = 0x003C
    const val PANE = 0x0041
    const val WIDTH = 0x007D
    const val SHEET = 0x0085
    const val COLORS = 0x0092
    const val SHORT_NUMBERS = 0x00BD
    const val BLANKS = 0x00BE
    const val CELL_LOOK = 0x00E0
    const val MERGED = 0x00E5
    const val WORDS = 0x00FC
    const val WORD = 0x00FD
    const val BLANK = 0x0201
    const val NUMBER = 0x0203
    const val LABEL = 0x0204
    const val YES_OR_ERROR = 0x0205
    const val FORMULA_WORDS = 0x0207
    const val HEIGHT = 0x0208
    const val WINDOW = 0x023E
    const val SHORT_NUMBER = 0x027E
    const val FORMAT = 0x041E
    const val STILL = 0x0008
    const val RTL = 0x0040
}
