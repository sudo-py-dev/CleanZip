package com.cleanfolder.app.office

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.Charset

/** Reads the words of a DOC from Word 97 to 2003. How they look is not read. */
internal class OldWord(
    private val file: Compound,
) {
    fun read(): Story {
        val main = file.stream("WordDocument") ?: throw IOException()
        val flags = main.getShort(10).toInt()
        if (flags and LOCKED != 0) throw OfficeLocked()
        // Word 6 and 95 have no such table
        if (main.getShort(2).toInt() and 0xFFFF < WORD_97) throw IOException()
        val table = file.stream(if (flags and SECOND_TABLE != 0) "1Table" else "0Table") ?: throw IOException()
        val facts = OldWordLines(main, table)
        val lines = linesOf(main, pieces(table, main.getInt(418), main.getInt(422)), main.getInt(76))
        val parts = ArrayList<Part>()
        val (rows, cells, cell) = Triple(ArrayList<List<Cell>>(), ArrayList<Cell>(), ArrayList<Part>())
        lines.take(WordReader.MOST).forEach { line ->
            val about = facts.at(line.end)
            when {
                about.isRowEnd -> {
                    rows += cells.toList()
                    cells.clear()
                }
                about.isInTable -> {
                    cell += lineOf(line.words)
                    if (line.isCell) cells += Cell(cell.toList()).also { cell.clear() }
                }
                else -> {
                    if (rows.isNotEmpty()) parts += tableOf(rows.toList()).also { rows.clear() }
                    parts += lineOf(line.words, about.level)
                }
            }
        }
        if (rows.isNotEmpty()) parts += tableOf(rows)
        return Story(parts, lines.size > WordReader.MOST, isBare = true)
    }

    private fun tableOf(rows: List<List<Cell>>) = Part.Table(rows, List(rows.maxOf { it.size }) { 1f })

    private fun lineOf(
        words: String,
        level: Int = 0,
    ) = Part.Line(listOf(Bit(clean(words))), level)

    /** The fields of Word keep their order in front of what it gives. */
    private fun clean(words: String) =
        words
            .replace(FIELD, "")
            .replace('\u000B', '\n')
            .replace('\u001E', '-')
            .filter { it >= ' ' || it == '\n' || it == '\t' }

    private class Piece(
        val letters: Int,
        val at: Int,
        /** One byte for each letter. */
        val isNarrow: Boolean,
    )

    private fun pieces(
        table: ByteBuffer,
        start: Int,
        size: Int,
    ): List<Piece> {
        if (start < 0 || size <= 0 || start + size > table.capacity()) throw IOException()
        // Other things can lie before it, each with its length
        var at = start // why: it goes over them
        while (at < start + size && table.get(at).toInt() == 1) at += 3 + table.getShort(at + 1)
        if (at + 5 > start + size || table.get(at).toInt() != 2) throw IOException()
        val count = (table.getInt(at + 1) - 4) / 12
        val ends = at + 5
        val facts = ends + (count + 1) * 4
        if (count <= 0 || facts + count * 8 > table.capacity()) throw IOException()
        return List(count) {
            val place = table.getInt(facts + it * 8 + 2)
            val letters = table.getInt(ends + (it + 1) * 4) - table.getInt(ends + it * 4)
            val isNarrow = place and NARROW != 0
            val from = place and NARROW.inv()
            Piece(letters, if (isNarrow) from / 2 else from, isNarrow)
        }
    }

    private class Line(
        val words: String,
        /** Where its last letter lies in the file. */
        val end: Int,
        val isCell: Boolean,
    )

    private fun linesOf(
        main: ByteBuffer,
        pieces: List<Piece>,
        most: Int,
    ): List<Line> {
        val lines = ArrayList<Line>()
        val words = StringBuilder()
        var left = most // why: notes and heads of pages come after the text
        pieces.forEach { piece ->
            val wide = if (piece.isNarrow) 1 else 2
            val count = minOf(piece.letters, left)
            if (piece.at < 0 || count <= 0 || piece.at + count.toLong() * wide > main.capacity()) return@forEach
            val letters = if (piece.isNarrow) NARROW_LETTERS else Charsets.UTF_16LE
            String(main.array(), piece.at, count * wide, letters).forEachIndexed { at, letter ->
                if (letter == PARAGRAPH || letter == CELL || letter == PAGE) {
                    lines += Line(words.toString(), piece.at + at * wide, letter == CELL)
                    words.clear()
                } else {
                    words.append(letter)
                }
            }
            left -= count
        }
        if (words.isNotEmpty()) lines += Line(words.toString(), 0, isCell = false)
        return lines
    }

    private companion object {
        const val LOCKED = 0x0100
        const val SECOND_TABLE = 0x0200
        const val WORD_97 = 0x00C1
        const val NARROW = 0x40000000
        const val PARAGRAPH = '\r'
        const val CELL = '\u0007'
        const val PAGE = '\u000C'
        val FIELD = Regex("\u0013[^\u0013\u0014\u0015]*[\u0014]?")
        val NARROW_LETTERS: Charset = Charset.forName("windows-1252")
    }
}
