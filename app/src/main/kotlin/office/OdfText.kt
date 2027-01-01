package com.cleanfolder.app.office

/** Reads the words of an OpenDocument file, in a text, on a slide or in a cell. */
class OdfText(
    private val styles: OdfStyles,
    /** Null: a size is seen beside the usual one of the text. */
    private val unit: Float? = null,
) {
    private val notes = ArrayList<Part.Line>()

    fun partsOf(
        place: Tag,
        list: String? = null,
        depth: Int = -1,
    ): List<Part> = place.inside.flatMap { partOf(it, list, depth) }

    /** They stand at the end, because the page has no bottom. */
    fun notes(): List<Part> = notes

    private fun partOf(
        tag: Tag,
        list: String?,
        depth: Int,
    ): List<Part> =
        when (tag.name) {
            "p" -> Paragraph(tag, 0).read()
            "h" -> Paragraph(tag, (tag.whole("outline-level") ?: 1).coerceIn(1, 9)).read()
            "list" -> listOf(tag, list, depth + 1)
            "table" -> listOf(tableOf(tag))
            "section", "index-body", "text-box", "table-of-content", "index-title", "bibliography" ->
                partsOf(tag, list, depth)
            "frame" -> frame(tag)
            else -> emptyList()
        }

    private fun listOf(
        tag: Tag,
        outer: String?,
        depth: Int,
    ): List<Part> {
        val name = tag["style-name"] ?: outer
        val level = styles.level(name, depth)
        val start = level?.whole("start-value") ?: 1
        val items = tag.inside.filter { it.name == "list-item" || it.name == "list-header" }
        return items.flatMapIndexed { at, item ->
            val parts = partsOf(item, name, depth)
            val first = parts.indexOfFirst { it is Part.Line && it.mark == null }
            val mark = if (item.name == "list-item") markOf(level, start + at) else null
            parts.mapIndexed { place, part ->
                val isOwn = place == first && item.inside.firstOrNull()?.name != "list"
                if (part is Part.Line && isOwn) part.marked(mark, depth) else part
            }
        }
    }

    private fun Part.Line.marked(
        mark: String?,
        depth: Int,
    ) = Part.Line(bits, level, mark, depth.coerceAtMost(WordNumbers.DEPTHS), side, isRtl)

    private fun markOf(
        level: Tag?,
        number: Int,
    ): String? {
        if (level?.name != "list-level-style-number") return WordNumbers.bulletOf(level?.get("bullet-char").orEmpty())
        val format = level["num-format"].orEmpty().ifEmpty { return null }
        return level["num-prefix"].orEmpty() + WordNumbers.numberAs(FORMATS[format], number) +
            level["num-suffix"].orEmpty()
    }

    fun tableOf(table: Tag): Part.Table {
        val widths =
            table.deep().filter { it.name == "table-column" }.flatMap { column ->
                val width = styles.fact("table-column", column["style-name"], "table-column", "column-width")
                val count = (column.whole("number-columns-repeated") ?: 1).coerceIn(1, MOST_COLUMNS)
                List(count) { OdfStyles.pointsOf(width) ?: 1f }
            }
        val rows = rowsOf(table).map(::cellsOf)
        val most = rows.maxOfOrNull { row -> row.sumOf { it.span } } ?: 0
        val all = widths.toList().let { if (it.size == most) it else List(most) { 1f } }
        val isRtl = styles.fact("table", table["style-name"], "table", "writing-mode")?.startsWith("rl")
        return Part.Table(rows, all, isRtl ?: false)
    }

    private fun rowsOf(place: Tag): List<Tag> =
        place.inside.flatMap {
            when (it.name) {
                "table-row" -> listOf(it)
                "table-header-rows", "table-rows", "table-row-group" -> rowsOf(it)
                else -> emptyList()
            }
        }

    private fun cellsOf(row: Tag): List<Cell> {
        var covered = 0 // why: a wide cell is followed by the ones that it covers
        return row.inside.mapNotNull { cell ->
            when (cell.name) {
                "table-cell" -> {
                    val span = (cell.whole("number-columns-spanned") ?: 1).coerceIn(1, MOST_COLUMNS)
                    covered = span - 1
                    Cell(partsOf(cell), span, backOf(cell["style-name"]))
                }
                // It belongs to the one beside it, or to the one above
                "covered-table-cell" -> if (covered > 0) null.also { covered-- } else Cell(emptyList())
                else -> null
            }
        }
    }

    /** On a slide a cell is filled like any other thing there. */
    private fun backOf(style: String?): Int? =
        colorOf(styles.fact("table-cell", style, "table-cell", "background-color"))
            ?: (styles.fill("table-cell", style) as? Fill.Plain)?.color

    private fun frame(tag: Tag): List<Part> {
        val box = tag.at("text-box")
        if (box != null) return partsOf(box)
        val way = tag.at("image")?.get("href")?.removePrefix("./") ?: return emptyList()
        return listOf(Part.Shot(way, OdfStyles.pointsOf(tag["width"]), OdfStyles.pointsOf(tag["height"])))
    }

    private inner class Paragraph(
        private val tag: Tag,
        private val level: Int,
    ) {
        private val style = tag["style-name"]
        private val bits = ArrayList<Bit>()
        private val shots = ArrayList<Part>()

        fun read(): List<Part> {
            take(
                tag,
                unit?.let { styles.ink("paragraph", style, Ink(size = it), 1f) } ?: styles.ink("paragraph", style),
            )
            val line = Part.Line(joined(bits), level, side = styles.side(style), isRtl = styles.isRtl(style))
            return if (bits.isEmpty() && shots.isNotEmpty()) shots else listOf(line) + shots
        }

        private fun take(
            place: Tag,
            ink: Ink,
        ) {
            place.inside.forEach { tag ->
                when (tag.name) {
                    "" -> say(tag.text.replace(SPACES, " "), ink)
                    "s" -> say(" ".repeat((tag.whole("c") ?: 1).coerceIn(1, MOST_SPACES)), ink)
                    "tab" -> say("\t", ink)
                    "line-break" -> say("\n", ink)
                    "span" -> {
                        val name = tag["style-name"]
                        take(
                            tag,
                            if (unit ==
                                null
                            ) {
                                styles.ink("text", name, ink)
                            } else {
                                styles.ink("text", name, ink, 1f)
                            },
                        )
                    }
                    "a" -> take(tag, tag["href"]?.takeIf { "://" in it }?.let { ink.copy(link = it) } ?: ink)
                    "note" -> note(tag, ink)
                    "frame" -> shots += frame(tag)
                    "annotation", "ruby-text", "tracked-changes" -> Unit
                    else -> take(tag, ink)
                }
            }
        }

        private fun say(
            text: String,
            ink: Ink,
        ) {
            bits += Bit(text, ink)
        }

        private fun note(
            tag: Tag,
            ink: Ink,
        ) {
            val lines =
                tag
                    .at("note-body")
                    ?.let { partsOf(it) }
                    .orEmpty()
                    .filterIsInstance<Part.Line>()
            val number = "${notes.count { it.mark != null } + 1}"
            say(number, ink.copy(raise = 1))
            notes += lines.mapIndexed { at, line -> Part.Line(line.bits, mark = number.takeIf { at == 0 }) }
        }
    }

    private companion object {
        const val MOST_COLUMNS = 64
        const val MOST_SPACES = 200
        val SPACES = Regex("[ \\t\\r\\n]+")
        val FORMATS = mapOf("a" to "lowerLetter", "A" to "upperLetter", "i" to "lowerRoman", "I" to "upperRoman")
    }
}
