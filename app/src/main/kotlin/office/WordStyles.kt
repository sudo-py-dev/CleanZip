package com.cleanfolder.app.office

/** How letters and lines look in a Word file: what the file says for all, for a style, and for these words alone. */
class WordStyles(
    tree: Tag?,
) {
    private val styles = tree?.all("style").orEmpty().associateBy { it["styleId"].orEmpty() }
    private val forAll = tree?.at("docDefaults", "rPrDefault", "rPr")
    private val usual = styles.values.firstOrNull { it["type"] == "paragraph" && it["default"] == "1" }?.get("styleId")

    /** Half points. All other sizes are seen beside it. */
    private val size =
        chain(usual).firstNotNullOfOrNull { it.at("rPr", "sz")?.number("val") }
            ?: forAll?.at("sz")?.number("val")
            ?: USUAL

    /** The style itself first, and then what it is made from. */
    private fun chain(id: String?): List<Tag> =
        generateSequence(styles[id]) { styles[it.at("basedOn")?.get("val")] }.take(DEEPEST).toList()

    /** Of a whole paragraph. [style] is the one of its letters. */
    fun lineInk(style: String?): Ink = inkOf(style ?: usual, Ink().with(forAll))

    fun inkOf(
        style: String?,
        under: Ink,
    ): Ink = chain(style).asReversed().fold(under) { ink, tag -> ink.with(tag.at("rPr")) }

    /** What a paragraph says itself, or what its style says. */
    fun fact(
        line: Tag?,
        vararg way: String,
    ): Tag? = line?.at(*way) ?: chain(styleOf(line)).firstNotNullOfOrNull { it.at("pPr", *way) }

    fun styleOf(line: Tag?) = line?.at("pStyle")?.get("val") ?: usual

    /** 1 is the biggest heading, 0 is none. */
    fun level(line: Tag?): Int {
        val outline = fact(line, "outlineLvl")?.whole("val")
        if (outline != null) return if (outline < BODY) outline + 1 else 0
        return chain(styleOf(line)).firstNotNullOfOrNull { style ->
            val name = style.at("name")?.get("val").orEmpty()
            if (name.equals("title", ignoreCase = true)) {
                1
            } else {
                HEADING
                    .matchEntire(name)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
            }
        } ?: 0
    }

    private fun Ink.with(own: Tag?): Ink {
        if (own == null) return this
        val line = own.at("u")
        val high = own.at("vertAlign")?.get("val")
        val marker = own.at("highlight")?.get("val")
        val shade = own.at("shd")?.get("fill")
        return copy(
            isBold = own.at("b")?.isOn() ?: isBold,
            isItalic = own.at("i")?.isOn() ?: isItalic,
            isUnderlined = line?.isOn() ?: isUnderlined,
            isStruck = own.at("strike")?.isOn() ?: own.at("dstrike")?.isOn() ?: isStruck,
            size = own.at("sz")?.number("val")?.let { it / this@WordStyles.size } ?: size,
            color = if (own.at("color") != null) colorOf(own.at("color")?.get("val")) else color,
            back =
                if (marker != null) {
                    MARKERS[marker]
                } else if (shade != null) {
                    colorOf(shade)
                } else {
                    back
                },
            raise = if (high != null) RAISES[high] ?: 0 else raise,
        )
    }

    /** The words of one run. [style] is a style for letters only. */
    fun runInk(
        run: Tag,
        under: Ink,
    ): Ink {
        val own = run.at("rPr")
        return inkOf(own?.at("rStyle")?.get("val"), under).with(own)
    }

    companion object {
        private const val USUAL = 20f
        private const val DEEPEST = 12
        private const val BODY = 9
        private val HEADING = Regex("heading ([1-9])", RegexOption.IGNORE_CASE)
        private val RAISES = mapOf("superscript" to 1, "subscript" to -1)
        private val MARKERS =
            mapOf(
                "yellow" to 0xFFFFFF00,
                "green" to 0xFF00FF00,
                "cyan" to 0xFF00FFFF,
                "magenta" to 0xFFFF00FF,
                "blue" to 0xFF0000FF,
                "red" to 0xFFFF0000,
                "darkBlue" to 0xFF000080,
                "darkCyan" to 0xFF008080,
                "darkGreen" to 0xFF008000,
                "darkMagenta" to 0xFF800080,
                "darkRed" to 0xFF800000,
                "darkYellow" to 0xFF808000,
                "darkGray" to 0xFF808080,
                "lightGray" to 0xFFC0C0C0,
                "black" to 0xFF000000,
            ).mapValues { it.value.toInt() }
    }
}

/** RRGGBB, with or without #. Null for none, and for the usual one. */
internal fun colorOf(hex: String?): Int? {
    val digits = hex?.removePrefix("#")?.takeIf { it.length == 6 } ?: return null
    return digits.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }
}

/** In the words of a style: width:120pt. */
internal fun pointsIn(
    style: String,
    name: String,
) = Regex("(?:^|;)\\s*$name:([\\d.]+)pt")
    .find(style)
    ?.groupValues
    ?.get(1)
    ?.toFloatOrNull()
