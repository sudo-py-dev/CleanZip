package com.cleanfolder.app.office

/** Colors, pictures and lines of the things on a slide. */
internal class SlideFills(
    private val layers: SlideLayers,
    private val links: Map<String, Parcel.Link>,
) {
    /** What is in this tag. Null: nothing is said, and [NOTHING] is said to be nothing. */
    fun inside(
        facts: Tag?,
        own: Int? = null,
    ): Fill? = facts?.inside?.firstNotNullOfOrNull { of(it, own) }

    fun of(
        tag: Tag,
        own: Int? = null,
    ): Fill? =
        when (tag.name) {
            "noFill" -> NOTHING
            "solidFill" -> color(tag, own)?.let(Fill::Plain)
            "gradFill" -> fade(tag, own)
            "blipFill" -> shot(tag)
            "pattFill" -> tag.at("bgClr")?.let { color(it, own) }?.let(Fill::Plain)
            else -> null
        }

    /** The color that lies in this tag. */
    fun color(
        tag: Tag?,
        own: Int? = null,
    ): Int? = tag?.inside?.firstNotNullOfOrNull { layers.tones.of(it, layers.names, own) }

    private fun fade(
        tag: Tag,
        own: Int?,
    ): Fill? {
        val colors =
            tag.at("gsLst")?.all("gs").orEmpty().mapNotNull { stop ->
                color(stop, own)?.let { (stop.number("pos") ?: 0f) / WHOLE to it }
            }
        if (colors.size < 2) return colors.firstOrNull()?.let { Fill.Plain(it.second) }
        val round = tag.at("path")?.at("fillToRect")
        val middle =
            round?.let {
                val part = { name: String -> (it.number(name) ?: 0f) / WHOLE }
                (part("l") + 1 - part("r")) / 2 to (part("t") + 1 - part("b")) / 2
            }
        return Fill.Fade(colors.sortedBy { it.first }, (tag.at("lin")?.number("ang") ?: DOWN) / ANGLE, middle)
    }

    fun shot(tag: Tag): Fill? {
        val way = tag.at("blip")?.get("r:embed") ?: return null
        val link = links[way] ?: layers.themeLinks[way] ?: return null
        if (link.isOutside) return null
        val cut = tag.at("srcRect")
        val parts = listOf("l", "t", "r", "b").map { (cut?.number(it) ?: 0f) / WHOLE }
        return Fill.Shot(link.way, parts, isRepeated = tag.at("tile") != null)
    }

    /** From the style of a shape, when the shape itself says nothing. */
    fun styled(style: Tag?): Fill? {
        val ref = style?.at("fillRef") ?: return null
        val number = ref.whole("idx") ?: return null
        return layers.fillStyle(number)?.let { of(it, color(ref)) }
    }

    fun rim(
        facts: Tag?,
        style: Tag?,
    ): Rim? {
        val ref = style?.at("lnRef")
        val base = ref?.whole("idx")?.let(layers::lineStyle)
        val line = facts?.at("ln")
        val fill = inside(line) ?: inside(base, color(ref))
        val color =
            when (fill) {
                is Fill.Plain -> fill.color
                is Fill.Fade -> fill.colors.first().second
                else -> return null
            }
        return Rim(color, (line?.number("w") ?: base?.number("w") ?: THIN) / WordReader.EMU)
    }

    companion object {
        val NOTHING = Fill.Plain(0)
        private const val WHOLE = 100_000f

        /** So many are in a degree. */
        const val ANGLE = 60_000f
        private const val DOWN = 90 * ANGLE
        private const val THIN = 9_525f
    }
}
