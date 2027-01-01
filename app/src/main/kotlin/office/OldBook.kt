package com.cleanfolder.app.office

import com.cleanfolder.app.office.OldRecords.BLANK
import com.cleanfolder.app.office.OldRecords.BLANKS
import com.cleanfolder.app.office.OldRecords.CELL_LOOK
import com.cleanfolder.app.office.OldRecords.COLORS
import com.cleanfolder.app.office.OldRecords.EXCEL_97
import com.cleanfolder.app.office.OldRecords.FONT
import com.cleanfolder.app.office.OldRecords.FORMAT
import com.cleanfolder.app.office.OldRecords.FORMULA
import com.cleanfolder.app.office.OldRecords.FORMULA_WORDS
import com.cleanfolder.app.office.OldRecords.FROM_1904
import com.cleanfolder.app.office.OldRecords.GOES_ON
import com.cleanfolder.app.office.OldRecords.HEIGHT
import com.cleanfolder.app.office.OldRecords.LABEL
import com.cleanfolder.app.office.OldRecords.LOCKED
import com.cleanfolder.app.office.OldRecords.MERGED
import com.cleanfolder.app.office.OldRecords.NUMBER
import com.cleanfolder.app.office.OldRecords.PANE
import com.cleanfolder.app.office.OldRecords.RTL
import com.cleanfolder.app.office.OldRecords.Record
import com.cleanfolder.app.office.OldRecords.SHEET
import com.cleanfolder.app.office.OldRecords.SHORT_NUMBER
import com.cleanfolder.app.office.OldRecords.SHORT_NUMBERS
import com.cleanfolder.app.office.OldRecords.SPARE
import com.cleanfolder.app.office.OldRecords.STILL
import com.cleanfolder.app.office.OldRecords.WIDTH
import com.cleanfolder.app.office.OldRecords.WINDOW
import com.cleanfolder.app.office.OldRecords.WORD
import com.cleanfolder.app.office.OldRecords.WORDS
import com.cleanfolder.app.office.OldRecords.YES_OR_ERROR
import com.cleanfolder.app.office.OldRecords.shortNumber
import java.io.IOException
import java.nio.ByteBuffer

/** Reads an XLS from Excel 97 to 2003: one record after the other, first for the whole book and then for each sheet. */
internal class OldBook(
    private val file: Compound,
) {
    private val words = ArrayList<String>()
    private val looks = OldLooks()
    private val sheets = ArrayList<Pair<String, Int>>()
    private var isFrom1904 = false // why: a record says it

    fun read(): Book {
        val raw = file.stream("Workbook") ?: throw IOException()
        val first = OldRecords.all(raw, 0).toList()
        if (first.firstOrNull()?.short(0) != EXCEL_97) throw IOException()
        first.forEachIndexed { at, record ->
            when (record.type) {
                LOCKED -> throw OfficeLocked()
                FROM_1904 -> isFrom1904 = record.short(0) == 1
                FONT -> looks.font(record.data)
                FORMAT -> looks.format(record.short(0), OldWords(listOf(record.data), 2).long())
                CELL_LOOK -> looks.cell(record.data)
                COLORS -> looks.colors(record.data)
                SHEET -> if (record.data.get(5).toInt() == 0) sheet(record) // otherwise it is a chart
                WORDS -> {
                    val more = first.drop(at + 1).takeWhile { it.type == GOES_ON }.map { it.data }
                    words += OldWords(listOf(record.data) + more, 8).all(record.data.getInt(4))
                }
            }
        }
        if (sheets.isEmpty()) throw IOException()
        return Book(sheets.map { (name, at) -> Sheet(name).read(OldRecords.all(raw, at)) })
    }

    private fun sheet(record: Record) {
        val isHidden = record.data.get(4).toInt() and 3 != 0
        if (!isHidden) sheets += OldWords(listOf(record.data), 6).short() to record.data.getInt(0)
    }

    private inner class Sheet(
        private val name: String,
    ) {
        private val maker = GridMaker()
        private val widths = HashMap<Int, Float>()
        private val heights = HashMap<Int, Float>()
        private val merged = ArrayList<Area>()
        private var still = 0 to 0 // why: a record says it
        private var isStill = false // why: the same
        private var isRtl = false // why: the same
        private var waiting: Pair<Int, Int>? = null // why: the words of a formula come after it

        fun read(records: Sequence<Record>): Grid {
            records.forEach(::take)
            val (rows, columns) = if (isStill) still else 0 to 0
            val shape =
                GridShape(
                    widths,
                    heights,
                    merged = merged,
                    stillRows = rows,
                    stillColumns = columns,
                    isRtl = isRtl,
                )
            return maker.make(name, shape)
        }

        private fun take(record: Record) {
            val data = record.data
            when (record.type) {
                WORD -> words.getOrNull(data.getInt(6))?.let { say(record, it) }
                LABEL -> say(record, OldWords(listOf(data), 6).long())
                NUMBER -> number(record, record.short(2), record.short(4), data.getDouble(6))
                SHORT_NUMBER -> number(record, record.short(2), record.short(4), shortNumber(data.getInt(6)))
                SHORT_NUMBERS ->
                    repeat((data.capacity() - SPARE - 6) / 6) {
                        val value = shortNumber(data.getInt(6 + it * 6))
                        number(record, record.short(2) + it, record.short(4 + it * 6), value)
                    }
                FORMULA -> formula(record)
                FORMULA_WORDS -> waiting?.let { (row, column) -> wait(row, column, data) }
                BLANKS ->
                    repeat((data.capacity() - SPARE - 6) / 2) {
                        add(record, record.short(2) + it, record.short(4 + it * 2), "")
                    }
                BLANK -> add(record, record.short(2), record.short(4), "")
                YES_OR_ERROR ->
                    if (data.get(7).toInt() == 0) say(record, if (data.get(6).toInt() == 1) "TRUE" else "FALSE")
                WIDTH -> width(record)
                HEIGHT -> height(record)
                MERGED ->
                    repeat(record.short(0).coerceAtMost((data.capacity() - 2) / 8)) {
                        val (top, bottom, left, right) = List(4) { at -> record.short(2 + it * 8 + at * 2) }
                        merged += Area(top, left, bottom, right)
                    }
                WINDOW -> {
                    isStill = record.short(0) and STILL != 0
                    isRtl = record.short(0) and RTL != 0
                }
                PANE -> still = record.short(2) to record.short(0)
            }
        }

        private fun wait(
            row: Int,
            column: Int,
            data: ByteBuffer,
        ) {
            maker.add(row, column, GridCell(OldWords(listOf(data), 0).long(), looks.look(look)))
            waiting = null
        }

        private var look = 0 // why: of the formula that waits

        private fun formula(record: Record) {
            val data = record.data
            // No number, but words that come next, a yes or a no, or a mistake
            if (record.short(12) == 0xFFFF) {
                if (data.get(6).toInt() == 0) waiting = record.short(0) to record.short(2)
                if (data.get(6).toInt() == 1) say(record, if (data.get(8).toInt() == 1) "TRUE" else "FALSE")
                look = record.short(4)
                return
            }
            number(record, record.short(2), record.short(4), data.getDouble(6))
        }

        private fun say(
            record: Record,
            text: String,
        ) = add(record, record.short(2), record.short(4), text)

        private fun add(
            record: Record,
            column: Int,
            look: Int,
            text: String,
        ) = maker.add(record.short(0), column, GridCell(text, looks.look(look)))

        private fun number(
            record: Record,
            column: Int,
            look: Int,
            value: Double,
        ) {
            val raw = value.toBigDecimal().toString()
            val text = looks.number(look)?.format(raw, isFrom1904) ?: NumberLook.plain(raw)
            maker.add(record.short(0), column, GridCell(text, looks.look(look), isNumber = true))
        }

        private fun width(record: Record) {
            val isHidden = record.short(8) and 1 != 0
            val width = if (isHidden) 0f else record.short(4) / 256f * 7 + 5
            (record.short(0)..record.short(2).coerceAtMost(255)).forEach { widths[it] = width }
        }

        private fun height(record: Record) {
            val isHidden = record.short(12) and 0x20 != 0
            val high = (record.short(6) and 0x7FFF) / 20f * BookStyles.DOTS
            if (isHidden) {
                heights[record.short(0)] = 0f
            } else if (high > 0) {
                heights[record.short(0)] = high
            }
        }
    }
}
