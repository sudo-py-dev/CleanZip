package com.cleanfolder.app.office

import java.nio.ByteBuffer

/** What a DOC says about its lines: which ones are headings, and which ones stand in a table. */
internal class OldWordLines(
    private val main: ByteBuffer,
    table: ByteBuffer,
) {
    class Facts(
        /** 1 to 9 is a heading. */
        val level: Int = 0,
        val isInTable: Boolean = false,
        /** It only says that a row of a table is over. */
        val isRowEnd: Boolean = false,
    )

    private val begins: IntArray
    private val facts: List<Facts>

    init {
        val (start, size) = main.getInt(258) to main.getInt(262)
        val count = (size - 4) / 8
        val isSound = start >= 0 && count > 0 && start.toLong() + size <= table.capacity()
        val pages =
            if (isSound) {
                List(
                    count,
                ) { table.getInt(start + (count + 1) * 4 + it * 4) and PAGES }
            } else {
                emptyList()
            }
        val all = pages.flatMap(::page).sortedBy { it.first }
        begins = all.map { it.first }.toIntArray()
        facts = all.map { it.second }
    }

    /** [place] is where a letter of the line lies in the file. */
    fun at(place: Int): Facts {
        val at = begins.binarySearch(place).let { if (it >= 0) it else -it - 2 }
        return facts.getOrNull(at) ?: NONE
    }

    private fun page(number: Int): List<Pair<Int, Facts>> {
        val at = number * PAGE
        if (at < 0 || at + PAGE > main.capacity()) return emptyList()
        val count = main.get(at + PAGE - 1).toInt() and 0xFF
        val places = at + (count + 1) * 4
        if (places + count * PLACE > at + PAGE) return emptyList()
        return List(count) { line ->
            val offset = (main.get(places + line * PLACE).toInt() and 0xFF) * 2
            main.getInt(at + line * 4) to if (offset == 0) NONE else factsAt(at + offset, at + PAGE)
        }
    }

    private fun factsAt(
        place: Int,
        end: Int,
    ): Facts {
        val short = main.get(place).toInt() and 0xFF
        val from = if (short == 0) place + 2 else place + 1
        val size = if (short == 0) (main.get(place + 1).toInt() and 0xFF) * 2 else short * 2 - 1
        val style = main.getShort(from).toInt()
        val orders = orders(from + 2, minOf(from + size, end))
        return Facts(style.takeIf { it in 1..9 } ?: 0, orders[IN_TABLE] == 1, orders[ROW_END] == 1)
    }

    /** Each order with the first byte of what it says. */
    private fun orders(
        from: Int,
        end: Int,
    ): Map<Int, Int> {
        val all = HashMap<Int, Int>()
        var at = from // why: each one says how long it is
        while (at + 3 <= end) {
            val order = main.getShort(at).toInt() and 0xFFFF
            all[order] = main.get(at + 2).toInt()
            at += 2 +
                when (order shr 13) {
                    0, 1 -> 1
                    2, 4, 5 -> 2
                    3 -> 4
                    7 -> 3
                    // The one that says how a table looks can be very long
                    else ->
                        if (order ==
                            TABLE
                        ) {
                            1 + (main.getShort(at + 2).toInt() and 0xFFFF)
                        } else {
                            1 +
                                (main.get(at + 2).toInt() and 0xFF)
                        }
                }
        }
        return all
    }

    private companion object {
        const val PAGE = 512
        const val PLACE = 13
        const val PAGES = 0x3FFFFF
        const val IN_TABLE = 0x2416
        const val ROW_END = 0x2417
        const val TABLE = 0xD608
        val NONE = Facts()
    }
}
