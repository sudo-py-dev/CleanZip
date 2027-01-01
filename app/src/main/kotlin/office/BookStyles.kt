package com.cleanfolder.app.office

/** How cells look in an Excel file, and how their numbers are written. */
class BookStyles(
    tree: Tag?,
    private val tones: Tones,
) {
    class Style(
        val look: CellLook,
        val number: NumberLook?,
    )

    private val own =
        tree
            ?.at("numFmts")
            ?.all("numFmt")
            .orEmpty()
            .mapNotNull { tag -> tag.whole("numFmtId")?.let { it to tag["formatCode"].orEmpty() } }
            .toMap()
    private val numbers = HashMap<Int, NumberLook?>()
    private val palette =
        tree
            ?.at("colors", "indexedColors")
            ?.all("rgbColor")
            ?.map { colorOf(it["rgb"]?.takeLast(6)) }
            ?: PALETTE.map { it or 0xFF000000.toInt() }

    private val styles: List<Style>

    init {
        val fonts = tree?.at("fonts")?.all("font").orEmpty()
        val fills = tree?.at("fills")?.all("fill").orEmpty()
        styles =
            tree?.at("cellXfs")?.all("xf").orEmpty().map { xf ->
                val id = xf.whole("numFmtId") ?: 0
                Style(
                    lookOf(fonts.getOrNull(xf.whole("fontId") ?: 0), fills.getOrNull(xf.whole("fillId") ?: 0), xf),
                    numbers.getOrPut(id) { NumberLook.of(id, own) },
                )
            }
    }

    operator fun get(number: Int): Style? = styles.getOrNull(number)

    private fun lookOf(
        font: Tag?,
        fill: Tag?,
        xf: Tag,
    ): CellLook {
        val pattern = fill?.at("patternFill")
        val stands = xf.at("alignment")
        return CellLook(
            font?.at("b")?.isOn() ?: false,
            font?.at("i")?.isOn() ?: false,
            font?.at("u")?.isOn() ?: false,
            (font?.at("sz")?.number("val") ?: POINTS) * DOTS,
            colorOf(font?.at("color")),
            if (pattern?.get("patternType") == "solid") colorOf(pattern.at("fgColor")) else null,
            SIDES[stands?.get("horizontal")],
            stands?.get("wrapText")?.let { stands.isOn("wrapText") } ?: false,
        )
    }

    private fun colorOf(tag: Tag?): Int? {
        val base =
            when {
                tag == null || tag["auto"] != null -> null
                tag["rgb"] != null -> colorOf(tag["rgb"]?.takeLast(6))
                tag["theme"] != null -> tones.numbered(tag.whole("theme") ?: 0)
                else -> tag.whole("indexed")?.let(palette::getOrNull)
            } ?: return null
        return tag?.number("tint")?.let { Tones.tinted(base, it) } ?: base
    }

    companion object {
        /** An inch has 72 points and 96 dots. */
        const val DOTS = 96f / 72
        private const val POINTS = 11f
        private val SIDES =
            mapOf(
                "left" to Side.START,
                "center" to Side.CENTER,
                "centerContinuous" to Side.CENTER,
                "right" to Side.END,
            )

        /** The colors that old files only have a number for. */
        internal val PALETTE: List<Int> =
            (
                "000000 FFFFFF FF0000 00FF00 0000FF FFFF00 FF00FF 00FFFF 000000 FFFFFF FF0000 00FF00 0000FF FFFF00 " +
                    "FF00FF 00FFFF 800000 008000 000080 808000 800080 008080 C0C0C0 808080 9999FF 993366 FFFFCC " +
                    "CCFFFF 660066 FF8080 0066CC CCCCFF 000080 FF00FF FFFF00 00FFFF 800080 800000 008080 0000FF " +
                    "00CCFF CCFFFF CCFFCC FFFF99 99CCFF FF99CC CC99FF FFCC99 3366FF 33CCCC 99CC00 FFCC00 FF9900 " +
                    "FF6600 666699 969696 003366 339966 003300 333300 993300 993366 333399 333333"
            ).split(' ').map { it.toInt(16) }
    }
}
