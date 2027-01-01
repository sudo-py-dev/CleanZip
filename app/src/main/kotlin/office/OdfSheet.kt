package com.cleanfolder.app.office

/** One sheet of an ODS. The same cells beside each other are only once in the file, with their number. */
internal class OdfSheet(
    private val table: Tag,
    private val styles: OdfStyles,
    private val still: OdfStill,
) {
    private val maker = GridMaker()
    private val widths = HashMap<Int, Float>()
    private val heights = HashMap<Int, Float>()
    private val merged = ArrayList<Area>()
    private val looks = HashMap<String?, CellLook>()
    private val usual = ArrayList<String?>()
    private var row = 0 // why: the file goes from one to the next

    fun read(): Grid {
        rows(table)
        val name = table["name"].orEmpty()
        val isRtl = styles.fact("table", table["style-name"], "table", "writing-mode")?.startsWith("rl")
        return maker.make(
            name,
            GridShape(
                widths,
                heights,
                merged = merged,
                stillRows = still.of(name, "Vertical"),
                stillColumns = still.of(name, "Horizontal"),
                isRtl = isRtl ?: false,
            ),
        )
    }

    private fun rows(place: Tag) {
        place.inside.forEach { tag ->
            when (tag.name) {
                "table-column" -> column(tag)
                "table-row" -> row(tag)
                "table-columns", "table-header-columns", "table-column-group", "table-rows", "table-header-rows",
                "table-row-group",
                -> rows(tag)
            }
        }
    }

    private fun column(tag: Tag) {
        val width = styles.fact("table-column", tag["style-name"], "table-column", "column-width")
        val dots = if (tag.isHidden) 0f else OdfStyles.pointsOf(width)?.times(BookStyles.DOTS)
        repeat((tag.whole("number-columns-repeated") ?: 1).coerceIn(1, MOST_REPEATED)) {
            if (dots != null) widths[usual.size] = dots
            usual += tag["default-cell-style-name"]
        }
    }

    private val Tag.isHidden get() = this["visibility"].let { it != null && it != "visible" }

    private fun row(tag: Tag) {
        val times = tag.whole("number-rows-repeated") ?: 1
        val cells = tag.inside.filter { it.name == "table-cell" || it.name == "covered-table-cell" }
        val isEmpty = cells.none { it.inside.isNotEmpty() || (it["style-name"] != null && it.repeats < MOST_REPEATED) }
        // The empty end of a sheet is one row, a million times
        repeat(if (isEmpty) 0 else times.coerceIn(1, MOST_REPEATED)) { again -> cellsOf(cells, row + again) }
        val height = styles.fact("table-row", tag["style-name"], "table-row", "row-height")
        val dots = if (tag.isHidden) 0f else OdfStyles.pointsOf(height)?.times(BookStyles.DOTS)
        if (dots != null) repeat(times.coerceIn(1, MOST_REPEATED)) { heights[row + it] = dots }
        row += times.coerceAtLeast(1)
    }

    private val Tag.repeats get() = (this.whole("number-columns-repeated") ?: 1).coerceAtLeast(1)

    private fun cellsOf(
        cells: List<Tag>,
        row: Int,
    ) = cells.fold(0) { column, cell ->
        val style = cell["style-name"]
        val text = cell.all("p").joinToString("\n") { it.words }
        // A whole empty row can have one color, up to the last column
        val times = if (text.isEmpty()) cell.repeats.coerceAtMost(MOST_COLORED) else cell.repeats
        val type = cell["value-type"]
        repeat(times.coerceAtMost(MOST_REPEATED)) { again ->
            val look = lookOf(style ?: usual.getOrNull(column + again))
            val isNumber = type != null && type != "string" && type != "boolean"
            maker.add(row, column + again, GridCell(text, look, isNumber))
        }
        val (high, wide) = listOf("rows", "columns").map { cell.whole("number-$it-spanned") ?: 1 }
        if (high > 1 || wide > 1) merged += Area(row, column, row + high - 1, column + wide - 1)
        column + cell.repeats
    }

    private fun lookOf(style: String?): CellLook =
        looks.getOrPut(style) {
            val ink = styles.ink("table-cell", style, Ink(size = POINTS), 1f)
            val back = styles.fact("table-cell", style, "table-cell", "background-color")
            CellLook(
                ink.isBold,
                ink.isItalic,
                ink.isUnderlined,
                ink.size * BookStyles.DOTS,
                ink.color,
                colorOf(back),
                when (styles.fact("table-cell", style, "paragraph", "text-align")) {
                    "center" -> Side.CENTER
                    "end", "right" -> Side.END
                    "start", "left" -> Side.START
                    else -> null
                },
                styles.fact("table-cell", style, "table-cell", "wrap-option") == "wrap",
            )
        }

    private companion object {
        const val POINTS = 10f
        const val MOST_REPEATED = 1_000
        const val MOST_COLORED = 64
    }
}
