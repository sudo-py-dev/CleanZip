package com.cleanfolder.app.office

import java.io.IOException

/** Reads a DOCX. What was deleted with "Track changes" stays away, and what was added is there. */
class WordReader(
    private val parcel: Parcel,
) {
    private val main =
        parcel
            .links("")
            .values
            .firstOrNull { it.kind == "officeDocument" }
            ?.way ?: "word/document.xml"
    private val folder = main.substringBeforeLast('/', "")
    private val links = parcel.links(main)
    private val styles = WordStyles(parcel.tree("$folder/styles.xml"))
    private val numbers = WordNumbers(parcel.tree("$folder/numbering.xml"))
    private val notes = ArrayList<Pair<String, String>>()

    fun read(): Story {
        val body = parcel.tree(main)?.at("body") ?: throw IOException()
        val parts = partsOf(body) + footnotes()
        return Story(parts.take(MOST), isCut = parts.size > MOST)
    }

    /** They stand at the end, because the page has no bottom. */
    private fun footnotes(): List<Part> =
        notes.flatMapIndexed { at, (file, id) ->
            val note = parcel.tree("$folder/$file.xml")?.inside?.firstOrNull { it["id"] == id }
            val lines =
                note
                    ?.let(::partsOf)
                    .orEmpty()
                    .filterIsInstance<Part.Line>()
                    .filter { it.text.isNotBlank() }
            lines.mapIndexed { line, it -> Part.Line(it.bits, mark = "${at + 1}".takeIf { line == 0 }, side = it.side) }
        }

    private fun partsOf(place: Tag): List<Part> =
        place.inside.flatMap { tag ->
            when (tag.name) {
                "p" -> Paragraph(tag).read()
                "tbl" -> listOf(tableOf(tag))
                "sdt" -> tag.at("sdtContent")?.let(::partsOf).orEmpty()
                "ins", "moveTo", "smartTag", "customXml", "txbxContent" -> partsOf(tag)
                "AlternateContent" -> chosen(tag)?.let(::partsOf).orEmpty()
                else -> emptyList()
            }
        }

    private fun tableOf(table: Tag): Part.Table {
        val grid =
            table
                .at("tblGrid")
                ?.all("gridCol")
                .orEmpty()
                .map { it.number("w") ?: 1f }
        val rows = rowsOf(table).map { row -> cellsOf(row).map(::cellOf) }
        val most = rows.maxOfOrNull { row -> row.sumOf { it.span } } ?: 0
        val widths = if (grid.size == most) grid else List(most) { 1f }
        return Part.Table(rows, widths, table.at("tblPr", "bidiVisual")?.isOn() ?: false)
    }

    private fun rowsOf(table: Tag): List<Tag> = named(table, "tr")

    private fun cellsOf(row: Tag): List<Tag> = named(row, "tc")

    /** A form can lie around a row or a cell. */
    private fun named(
        place: Tag,
        name: String,
    ): List<Tag> =
        place.inside.flatMap {
            when (it.name) {
                name -> listOf(it)
                "sdt" -> it.at("sdtContent")?.let { inside -> named(inside, name) }.orEmpty()
                "ins", "customXml" -> named(it, name)
                else -> emptyList()
            }
        }

    private fun cellOf(cell: Tag): Cell {
        val facts = cell.at("tcPr")
        // It belongs to the one above
        val goesOn = facts?.at("vMerge")?.let { it["val"] != "restart" } ?: false
        return Cell(
            if (goesOn) emptyList() else partsOf(cell),
            (facts?.at("gridSpan")?.whole("val") ?: 1).coerceIn(1, MOST_COLUMNS),
            colorOf(facts?.at("shd")?.get("fill")),
        )
    }

    private fun chosen(tag: Tag) = tag.at("Choice") ?: tag.at("Fallback")

    /** One paragraph can become more parts, when pictures stand in it. */
    private inner class Paragraph(
        private val tag: Tag,
    ) {
        private val facts = tag.at("pPr")
        private val parts = ArrayList<Part>()
        private val bits = ArrayList<Bit>()
        private val later = ArrayList<Part>()

        fun read(): List<Part> {
            tag.inside.forEach { take(it, styles.lineInk(styles.styleOf(facts))) }
            if (bits.isNotEmpty() || parts.isEmpty()) endLine()
            return parts + later
        }

        private fun endLine() {
            val list = styles.fact(facts, "numPr", "numId")?.get("val")
            val depth = (styles.fact(facts, "numPr", "ilvl")?.whole("val") ?: 0).coerceIn(0, WordNumbers.DEPTHS - 1)
            val mark = if (list == null || bits.isEmpty()) null else numbers.next(list, depth)
            val side = styles.fact(facts, "jc")?.get("val")
            val isRtl = styles.fact(facts, "bidi")?.isOn()
            val at = if (mark == null) 0 else depth
            parts += Part.Line(joined(bits), styles.level(facts), mark, at, SIDES[side] ?: Side.START, isRtl)
            bits.clear()
        }

        private fun take(
            tag: Tag,
            ink: Ink,
        ) {
            when (tag.name) {
                "r" -> styles.runInk(tag, ink).let { own -> if (!isHidden(tag)) tag.inside.forEach { word(it, own) } }
                "hyperlink" -> {
                    val goal = links[tag["r:id"]]?.takeIf { it.isOutside }?.way
                    tag.inside.forEach { take(it, if (goal == null) ink else ink.copy(link = goal)) }
                }
                "sdt" -> tag.at("sdtContent")?.inside?.forEach { take(it, ink) }
                "f" -> fraction(tag, ink)
                "del", "moveFrom", "pPr", "rPr" -> Unit
                "AlternateContent" -> chosen(tag)?.inside?.forEach { take(it, ink) }
                else -> tag.inside.forEach { take(it, ink) }
            }
        }

        /** Of a formula, in one line. */
        private fun fraction(
            tag: Tag,
            ink: Ink,
        ) = listOf("(" to tag.at("num"), ")/(" to tag.at("den"), ")" to null).forEach { (sign, part) ->
            bits += Bit(sign, ink)
            part?.inside?.forEach { take(it, ink) }
        }

        private fun isHidden(run: Tag) = run.at("rPr", "vanish")?.isOn() ?: false

        private fun word(
            tag: Tag,
            ink: Ink,
        ) {
            when (tag.name) {
                "t" -> bits += Bit(tag.words, ink)
                "tab" -> bits += Bit("\t", ink)
                "cr" -> bits += Bit("\n", ink)
                "br" -> if (tag["type"] != "page") bits += Bit("\n", ink)
                "noBreakHyphen" -> bits += Bit("-", ink)
                "sym" -> bits += Bit(WordNumbers.BULLET, ink)
                "footnoteReference", "endnoteReference" -> {
                    notes += tag.name.removeSuffix("Reference") + "s" to tag["id"].orEmpty()
                    bits += Bit("${notes.size}", ink.copy(raise = 1))
                }
                "drawing", "pict", "object" -> picture(tag)
                "AlternateContent" -> chosen(tag)?.inside?.forEach { word(it, ink) }
            }
        }

        private fun picture(tag: Tag) {
            val all = tag.deep().toList()
            val box = all.firstOrNull { it.name == "txbxContent" }
            if (box != null) later += partsOf(box)
            val way = all.firstNotNullOfOrNull { links[it["r:embed"] ?: it["r:id"].takeIf { _ -> it.name == PICTURE }] }
            if (way == null || way.isOutside || way.kind != "image") return
            if (bits.isNotEmpty()) endLine()
            val size = all.firstOrNull { it.name == "extent" }
            val old = all.firstNotNullOfOrNull { it["style"] }.orEmpty()
            parts +=
                Part.Shot(
                    way.way,
                    size?.number("cx")?.div(EMU) ?: pointsIn(old, "width"),
                    size?.number("cy")?.div(EMU) ?: pointsIn(old, "height"),
                )
        }
    }

    companion object {
        /** So many are in a point. */
        internal const val EMU = 12_700f
        internal const val MOST = 30_000
        private const val MOST_COLUMNS = 64
        private const val PICTURE = "imagedata"
        private val SIDES =
            mapOf("center" to Side.CENTER, "right" to Side.END, "end" to Side.END, "both" to Side.BOTH)
    }
}
