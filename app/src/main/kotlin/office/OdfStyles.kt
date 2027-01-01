package com.cleanfolder.app.office

/** How things look in an OpenDocument file. What one style does not say, the one that it is made from does. */
class OdfStyles(
    content: Tag,
    common: Tag?,
) {
    private val all =
        listOfNotNull(common?.at("styles"), common?.at("automatic-styles"), content.at("automatic-styles"))
            .flatMap { it.inside }
    private val named = all.filter { it.name == "style" }.associateBy { it["family"] to it["name"] }
    private val lists = all.filter { it.name == "list-style" }.associateBy { it["name"] }
    private val usual = all.filter { it.name == "default-style" }.associateBy { it["family"] }
    private val fades = all.filter { it.name == "gradient" }.associateBy { it["name"] }

    val master =
        common
            ?.at("master-styles")
            ?.all("master-page")
            .orEmpty()
            .associateBy { it["name"] }

    /** The size of the usual letters, in points. */
    private val size =
        chain("paragraph", "Standard")
            .firstNotNullOfOrNull { it.at("text-properties")?.get("font-size") }
            ?.let(::pointsOf)
            ?: USUAL

    fun chain(
        family: String,
        name: String?,
    ): List<Tag> {
        val own = generateSequence(named[family to name]) { named[family to it["parent-style-name"]] }.take(DEEPEST)
        return own.toList() + listOfNotNull(usual[family])
    }

    /** The nearest word about it. [part] is text, paragraph, table-cell and so on. */
    fun fact(
        family: String,
        name: String?,
        part: String,
        fact: String,
    ): String? = chain(family, name).firstNotNullOfOrNull { it.at("$part-properties")?.get(fact) }

    fun ink(
        family: String,
        name: String?,
        under: Ink = Ink(),
        /** On slides a size is in points, and in a text it is seen beside the usual one. */
        unit: Float = size,
    ): Ink = chain(family, name).asReversed().fold(under) { ink, tag -> ink.with(tag.at("text-properties"), unit) }

    private fun Ink.with(
        own: Tag?,
        unit: Float,
    ): Ink {
        if (own == null) return this
        val letters = own["font-size"]
        val high = own["text-position"]
        return copy(
            isBold = own["font-weight"]?.let { it == "bold" || (it.toIntOrNull() ?: 0) >= BOLD } ?: isBold,
            isItalic = own["font-style"]?.let { it != "normal" } ?: isItalic,
            isUnderlined = own["text-underline-style"]?.let { it != "none" } ?: isUnderlined,
            isStruck = own["text-line-through-style"]?.let { it != "none" } ?: isStruck,
            size =
                when {
                    letters == null -> size
                    letters.endsWith("%") -> size * (letters.dropLast(1).toFloatOrNull() ?: 100f) / 100
                    else -> pointsOf(letters)?.div(unit) ?: size
                },
            color = own["color"]?.let(::colorOf) ?: color,
            back = own["background-color"]?.let { if (it == "transparent") null else colorOf(it) } ?: back,
            raise =
                high?.let {
                    if (it.startsWith("super")) {
                        1
                    } else if (it.startsWith("sub")) {
                        -1
                    } else {
                        0
                    }
                } ?: raise,
        )
    }

    /** LibreOffice writes start for the left and end for the right, also where it is read from the right. */
    fun side(name: String?): Side {
        val side = SIDES[fact("paragraph", name, "paragraph", "text-align")]
        if (isRtl(name) != true) return side ?: Side.START
        return if (side == Side.START) {
            Side.END
        } else if (side == Side.END) {
            Side.START
        } else {
            side ?: Side.START
        }
    }

    fun isRtl(name: String?): Boolean? =
        fact("paragraph", name, "paragraph", "writing-mode")?.takeIf { it != "page" }?.startsWith("rl")

    fun level(
        list: String?,
        depth: Int,
    ): Tag? = lists[list]?.inside?.firstOrNull { it.whole("level") == depth + 1 }

    /** What a shape or a page is filled with. */
    fun fill(
        family: String,
        name: String?,
        part: String = "graphic",
    ): Fill? {
        val fact = { what: String -> fact(family, name, part, what) }
        return when (fact("fill")) {
            "solid" -> colorOf(fact("fill-color"))?.let(Fill::Plain)
            "gradient" -> {
                val fade = fades[fact("fill-gradient-name")]
                val ends = listOfNotNull(colorOf(fade?.get("start-color")), colorOf(fade?.get("end-color")))
                if (ends.size == 2) Fill.Fade(listOf(0f to ends[0], 1f to ends[1]), DOWN) else null
            }
            else -> null
        }
    }

    companion object {
        private const val USUAL = 12f
        private const val BOLD = 600
        private const val DEEPEST = 12
        private const val DOWN = 90f
        private val SIDES =
            mapOf(
                "start" to Side.START,
                "left" to Side.START,
                "center" to Side.CENTER,
                "end" to Side.END,
                "right" to Side.END,
                "justify" to Side.BOTH,
            )
        private val LENGTH = Regex("(-?[\\d.]+)(pt|cm|mm|in|px|pc)")
        private val UNITS =
            mapOf(
                "pt" to 1f,
                "cm" to 28.3465f,
                "mm" to 2.83465f,
                "in" to 72f,
                "px" to 0.75f,
                "pc" to 12f,
            )

        /** 2.5cm */
        fun pointsOf(length: String?): Float? {
            val (number, unit) = LENGTH.matchEntire(length.orEmpty())?.destructured ?: return null
            return number.toFloatOrNull()?.times(UNITS.getValue(unit))
        }
    }
}
