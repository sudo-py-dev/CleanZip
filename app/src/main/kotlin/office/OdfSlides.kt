package com.cleanfolder.app.office

import java.io.IOException

/** Reads the slides of an ODP. */
internal class OdfSlides(
    private val body: Tag,
    private val styles: OdfStyles,
    private val common: Tag?,
    /** The chart that lies there. */
    private val charts: (String) -> Chart?,
) {
    private val pages = body.all("page")

    fun read(): Show {
        if (pages.isEmpty()) throw IOException()
        val master = styles.master[pages.first()["master-page-name"]]
        val page =
            common
                ?.at("automatic-styles")
                ?.all("page-layout")
                ?.firstOrNull { it["name"] == master?.get("page-layout-name") }
                ?.at("page-layout-properties")
        val (wide, high) = OdfStyles.pointsOf(page?.get("page-width")) to OdfStyles.pointsOf(page?.get("page-height"))
        return Show(wide ?: WIDTH, high ?: HEIGHT, pages.size) { slide(pages[it]) }
    }

    private fun slide(page: Tag): Slide {
        val master = styles.master[page["master-page-name"]]
        val back =
            listOf(page["style-name"], master?.get("style-name"))
                .firstNotNullOfOrNull { styles.fill("drawing-page", it, "drawing-page") }
        val below = master?.let { things(it, isMaster = true) }.orEmpty()
        return Slide(back, below + things(page, isMaster = false))
    }

    private fun things(
        place: Tag,
        isMaster: Boolean,
        depth: Int = 0,
    ): List<Thing> =
        place.inside.flatMap { tag ->
            when {
                // Where the slide puts its own things
                isMaster && tag["class"] != null -> emptyList()
                tag.name == "g" && depth < DEEPEST -> things(tag, isMaster, depth + 1)
                tag.name == "line" -> listOfNotNull(line(tag))
                else -> listOfNotNull(OdfPlaces.placeOf(tag)?.let { thing(tag, it) })
            }
        }

    private fun familyOf(tag: Tag) =
        if (styles.chain("presentation", tag["style-name"]).any { it.name == "style" }) "presentation" else "graphic"

    private fun line(tag: Tag): Thing? {
        val (x1, y1, x2, y2) = listOf("x1", "y1", "x2", "y2").map { OdfStyles.pointsOf(tag[it]) ?: return null }
        val place = Place(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2) - minOf(x1, x2), maxOf(y1, y2) - minOf(y1, y2))
        val isMirrored = (x1 < x2) != (y1 < y2)
        return Thing(place, ThingLook("line", rim = rimOf(tag, familyOf(tag)), isMirrored = isMirrored))
    }

    private fun thing(
        tag: Tag,
        place: Place,
    ): Thing? {
        val family = familyOf(tag)
        val table = tag.at("table")
        if (table != null) return Thing(place, table = board(table, place))
        val chart =
            tag
                .at("object")
                ?.get("href")
                ?.removePrefix("./")
                ?.let(charts)
        if (chart != null) return Thing(place, chart = chart)
        val shot = tag.at("image")?.get("href")?.removePrefix("./")
        if (shot != null) return Thing(place, ThingLook(fill = Fill.Shot(shot)))
        val form =
            when (tag.name) {
                "ellipse", "circle" -> "ellipse"
                "custom-shape" ->
                    tag
                        .at("enhanced-geometry")
                        ?.get("type")
                        .orEmpty()
                        .let { FORMS[it] ?: it.removePrefix("ooxml-") }
                "frame", "rect" -> "rect"
                else -> return null
            }
        val writing = writing(tag.at("text-box") ?: tag, tag, family)
        val look =
            ThingLook(
                form,
                fill = styles.fill(family, tag["style-name"]),
                rim = rimOf(tag, family),
                turn = -Math.toDegrees(OdfPlaces.turnOf(tag).toDouble()).toFloat(),
            )
        return Thing(place, look, writing)
    }

    private fun rimOf(
        tag: Tag,
        family: String,
    ): Rim? {
        val fact = { what: String -> styles.fact(family, tag["style-name"], "graphic", what) }
        if (fact("stroke").let { it == null || it == "none" }) return null
        return Rim(colorOf(fact("stroke-color")) ?: Tones.BLACK, OdfStyles.pointsOf(fact("stroke-width")) ?: THIN)
    }

    private fun writing(
        box: Tag,
        tag: Tag,
        family: String,
    ): Writing? {
        val style = tag["style-name"]
        val base = styles.ink(family, style, Ink(size = POINTS), 1f)
        val lines = OdfText(styles, base.size).partsOf(box).filterIsInstance<Part.Line>()
        if (lines.all { it.text.isBlank() }) return null
        val side = styles.fact(family, style, "paragraph", "text-align")
        val stands = styles.fact(family, style, "graphic", "textarea-vertical-align")
        return Writing(
            lines.map { it.onSlide(base, if (side == "center") Side.CENTER else Side.START) },
            STANDS[stands] ?: Side.START,
            wraps = styles.fact(family, style, "graphic", "wrap-option") != "no-wrap",
        )
    }

    private fun Part.Line.onSlide(
        base: Ink,
        usual: Side,
    ): SlideLine {
        val own =
            bits.map { (text, ink) ->
                Bit(text, ink.copy(isBold = ink.isBold || base.isBold, color = ink.color ?: base.color))
            }
        val start = if (mark == null) 0f else (depth + 1) * STEP
        return SlideLine(
            own.ifEmpty { listOf(Bit("", base)) },
            mark,
            start,
            -STEP,
            side.takeIf { it != Side.START } ?: usual,
            isRtl,
        )
    }

    private fun board(
        table: Tag,
        place: Place,
    ): Board {
        val read = OdfText(styles, POINTS).tableOf(table)
        val scale = place.width / read.widths.sum().coerceAtLeast(1f)
        val rows =
            read.rows.map { row ->
                row.flatMap { cell ->
                    val lines = cell.parts.filterIsInstance<Part.Line>().map { it.onSlide(Ink(), Side.START) }
                    val own = BoardCell(Writing(lines), cell.back?.let(Fill::Plain), cell.span)
                    listOf(own) + List(cell.span - 1) { null }
                }
            }
        return Board(read.widths.map { it * scale }, List(rows.size) { place.height / rows.size }, rows)
    }

    private companion object {
        const val WIDTH = 793.7f
        const val HEIGHT = 446.5f
        const val POINTS = 18f
        const val STEP = 18f
        const val THIN = 1f
        const val DEEPEST = 20
        val STANDS = mapOf("middle" to Side.CENTER, "bottom" to Side.END)
        val FORMS =
            mapOf(
                "ellipse" to "ellipse",
                "round-rectangle" to "roundRect",
                "isosceles-triangle" to "triangle",
                "right-triangle" to "rtTriangle",
                "diamond" to "diamond",
                "right-arrow" to "rightArrow",
                "left-arrow" to "leftArrow",
                "hexagon" to "hexagon",
                "pentagon-right" to "homePlate",
                "chevron" to "chevron",
            )
    }
}
