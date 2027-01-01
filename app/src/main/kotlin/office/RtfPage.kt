package com.cleanfolder.app.office

/** Puts the words of an RTF into lines, and the lines into tables. */
internal class RtfPage {
    private val parts = ArrayList<Part>()
    private val bits = ArrayList<Bit>()
    private val cell = ArrayList<Part>()
    private val cells = ArrayList<Cell>()
    private val table = RtfTable()
    private val edges = ArrayList<Int>()
    private var isInTable = false // why: the lines say it one by one
    private var side = Side.START // why: an order holds until the next one
    private var isRtl: Boolean? = null // why: the same
    private var level = 0 // why: the same
    private var depth = 0 // why: the same

    /** For the words that come now. */
    var link: String? = null // why: the same

    /** Before the line that is not done yet. */
    var mark: String? = null // why: the same

    val isFull get() = parts.size + table.size > WordReader.MOST

    fun add(
        text: String,
        ink: Ink,
    ) {
        bits += Bit(text, if (link == null) ink else ink.copy(link = link))
    }

    fun show(way: String) {
        if (bits.isNotEmpty()) endLine()
        (if (isInTable) cell else parts) += Part.Shot(way)
    }

    fun order(
        name: String,
        number: Int?,
    ) {
        when (name) {
            "par", "sect" -> endLine()
            "pard" -> {
                side = Side.START
                isRtl = null
                level = 0
                depth = 0
                isInTable = false
            }
            "intbl" -> isInTable = true
            "qc" -> side = Side.CENTER
            "qr" -> side = Side.END
            "qj" -> side = Side.BOTH
            "ql" -> side = Side.START
            "rtlpar" -> isRtl = true
            "ltrpar" -> isRtl = false
            "outlinelevel" -> level = (number ?: -1) + 1
            "ilvl" -> depth = (number ?: 0).coerceIn(0, WordNumbers.DEPTHS)
            "trowd" -> edges.clear()
            "cellx" -> edges += number ?: 0
            "cell" -> {
                isInTable = true
                endLine()
                cells += Cell(cell.toList())
                cell.clear()
            }
            "row" -> endRow()
        }
    }

    private fun endLine() {
        val line = Part.Line(joined(bits), level, mark, depth, sideNow(), isRtl)
        bits.clear()
        mark = null
        link = null
        if (isInTable) {
            cell += line
        } else {
            endTable()
            parts += line
        }
    }

    /** RTF counts from the left, and all others from where the reading begins. */
    private fun sideNow() =
        when {
            isRtl != true -> side
            side == Side.END -> Side.START
            else -> side
        }

    private fun endRow() {
        if (cells.isNotEmpty()) table.add(cells.toList(), edges.toList())
        cells.clear()
        isInTable = false
    }

    private fun endTable() {
        table.end()?.let { parts += it }
    }

    fun end(): Story {
        val isCut = isFull
        isInTable = false
        if (bits.isNotEmpty()) endLine()
        endTable()
        return Story(parts, isCut).evened()
    }
}
