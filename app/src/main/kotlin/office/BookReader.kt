package com.cleanfolder.app.office

import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.InputStream

/** Reads an XLSX. A sheet can be very long, so it is never in the memory as XML. */
class BookReader(
    private val parcel: Parcel,
) {
    private val main =
        parcel
            .links("")
            .values
            .firstOrNull { it.kind == "officeDocument" }
            ?.way ?: "xl/workbook.xml"
    private val book = parcel.tree(main) ?: throw IOException()
    private val links = parcel.links(main)
    private val styles = BookStyles(part("styles")?.let(parcel::tree), Tones(part("theme")?.let(parcel::tree)))
    private val words = part("sharedStrings")?.let { parcel.read(it, ::wordsOf) }.orEmpty()
    private val isFrom1904 = book.at("workbookPr")?.get("date1904").let { it == "1" || it == "true" }

    private fun part(kind: String) = links.values.firstOrNull { it.kind == kind }?.way

    fun read(): Book {
        val sheets =
            book
                .at("sheets")
                ?.all("sheet")
                .orEmpty()
                .filter { it["state"] == null || it["state"] == "visible" }
        val grids =
            sheets.take(MOST_SHEETS).mapNotNull { sheet ->
                val link = links[sheet["r:id"]]?.takeIf { it.kind == "worksheet" } ?: return@mapNotNull null
                parcel.read(link.way) { Sheet(sheet["name"].orEmpty()).read(it) }
            }
        if (grids.isEmpty()) throw IOException()
        return Book(grids)
    }

    /** Words that stand in more than one cell are only once in the file. */
    private fun wordsOf(stream: InputStream): List<String> {
        val all = ArrayList<String>()
        val now = StringBuilder()
        val inside = ArrayList<String>()
        Tag.walk(stream) { xml, event ->
            when (event) {
                XmlPullParser.START_TAG -> inside += xml.name.also { if (it == "si") now.clear() }
                XmlPullParser.TEXT -> if (inside.last() == "t" && SOUND !in inside) now.append(xml.text)
                XmlPullParser.END_TAG -> {
                    inside.removeAt(inside.lastIndex)
                    if (xml.name == "si") all += now.toString()
                }
            }
        }
        return all
    }

    private inner class Sheet(
        private val name: String,
    ) {
        private val maker = GridMaker()
        private val widths = HashMap<Int, Float>()
        private val heights = HashMap<Int, Float>()
        private val merged = ArrayList<Area>()
        private var shape = GridShape() // why: the file says it in more than one place
        private var row = -1 // why: the file goes from one to the next
        private var column = -1 // why: the same
        private var facts = emptyMap<String, String>() // why: of the cell that is read now
        private val value = StringBuilder()
        private var isValue = false // why: words also stand in formulas, which nobody wants to see

        fun read(stream: InputStream): Grid {
            Tag.walk(stream) { xml, event ->
                when (event) {
                    XmlPullParser.START_TAG -> begin(xml.name, Tag.facts(xml))
                    XmlPullParser.TEXT -> if (isValue) value.append(xml.text)
                    XmlPullParser.END_TAG -> end(xml.name)
                }
            }
            val still = shape.stillRows to shape.stillColumns
            return maker.make(
                name,
                GridShape(
                    widths,
                    heights,
                    shape.width,
                    shape.height,
                    merged,
                    still.first,
                    still.second,
                    shape.isRtl,
                ),
            )
        }

        private fun begin(
            tag: String,
            all: Map<String, String>,
        ) {
            when (tag) {
                "row" -> {
                    row = all["r"]?.toIntOrNull()?.minus(1) ?: (row + 1)
                    column = -1
                    val height = all["ht"]?.toFloatOrNull()?.times(BookStyles.DOTS)
                    if (all["hidden"] in YES) {
                        heights[row] = 0f
                    } else if (height != null) {
                        heights[row] = height
                    }
                }
                "c" -> {
                    facts = all
                    column = all["r"]?.let(Area::of)?.left ?: (column + 1)
                    value.clear()
                }
                "v", "t" -> isValue = true
                "col" -> width(all)
                "mergeCell" -> if (merged.size < MOST_MERGED) all["ref"]?.let(Area::of)?.let { merged += it }
                "sheetView" -> shape = GridShape(isRtl = all["rightToLeft"] in YES)
                "pane" -> if (all["state"].orEmpty().startsWith("frozen")) still(all)
                "sheetFormatPr" -> usual(all)
            }
        }

        private fun still(all: Map<String, String>) {
            val (rows, columns) = listOf("ySplit", "xSplit").map { all[it]?.toFloatOrNull()?.toInt() ?: 0 }
            shape = GridShape(stillRows = rows, stillColumns = columns, isRtl = shape.isRtl)
        }

        private fun usual(all: Map<String, String>) {
            shape =
                GridShape(
                    width = all["defaultColWidth"]?.toFloatOrNull()?.let(::dotsOf) ?: GridShape.WIDTH,
                    height =
                        all["defaultRowHeight"]?.toFloatOrNull()?.times(BookStyles.DOTS) ?: GridShape.HEIGHT,
                    stillRows = shape.stillRows,
                    stillColumns = shape.stillColumns,
                    isRtl = shape.isRtl,
                )
        }

        private fun width(all: Map<String, String>) {
            val from = all["min"]?.toIntOrNull() ?: return
            val to = (all["max"]?.toIntOrNull() ?: from).coerceAtMost(from + MOST_COLUMNS)
            val width = if (all["hidden"] in YES) 0f else all["width"]?.toFloatOrNull()?.let(::dotsOf) ?: return
            (from..to).forEach { widths[it - 1] = width }
        }

        private fun end(tag: String) {
            when (tag) {
                "v", "t" -> isValue = false
                "c" -> {
                    val style = styles[facts["s"]?.toIntOrNull() ?: 0]
                    val look = style?.look ?: CellLook.PLAIN
                    maker.add(row, column, cellOf(value.toString(), facts["t"] ?: "n", look, style?.number))
                }
            }
        }

        private fun cellOf(
            raw: String,
            type: String,
            look: CellLook,
            number: NumberLook?,
        ) = when (type) {
            "s" -> GridCell(raw.toIntOrNull()?.let(words::getOrNull).orEmpty(), look)
            "b" -> GridCell(if (raw == "1") "TRUE" else "FALSE", look.copy(side = look.side ?: Side.CENTER))
            "e" -> GridCell(raw, look.copy(side = look.side ?: Side.CENTER))
            "n" -> GridCell(number?.format(raw, isFrom1904) ?: NumberLook.plain(raw), look, isNumber = true)
            else -> GridCell(raw, look)
        }
    }

    private companion object {
        /** How a word is spoken, in Japanese files. */
        const val SOUND = "rPh"
        const val MOST_SHEETS = 300
        const val MOST_MERGED = 5_000
        const val MOST_COLUMNS = 1_000
        val YES = setOf("1", "true")

        /** Excel counts how many digits fit. */
        fun dotsOf(digits: Float) = digits * 7 + 5
    }
}
