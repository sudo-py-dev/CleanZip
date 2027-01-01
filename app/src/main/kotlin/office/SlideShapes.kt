package com.cleanfolder.app.office

/** Turns the shapes of one layer into things with a place on the slide. */
internal class SlideShapes(
    private val layers: SlideLayers,
    private val layer: SlideLayers.Layer,
    private val parcel: Parcel,
) {
    private val fills = SlideFills(layers, layer.links)
    private val words = SlideWords(layers, fills, layer.links)
    private val boards = SlideBoards(fills, words, layers)

    /** From the numbers of a group to points on the slide. */
    private class Frame(
        val scaleX: Float = 1 / WordReader.EMU,
        val scaleY: Float = 1 / WordReader.EMU,
        val left: Float = 0f,
        val top: Float = 0f,
    ) {
        fun place(
            at: Tag?,
            size: Tag?,
        ): Place? {
            val (x, y) = (at?.number("x") ?: return null) to (at.number("y") ?: return null)
            val (width, height) = (size?.number("cx") ?: return null) to (size.number("cy") ?: return null)
            return Place(left + x * scaleX, top + y * scaleY, width * scaleX, height * scaleY)
        }

        fun within(group: Tag?): Frame {
            val form = group?.at("xfrm")
            val place = place(form?.at("off"), form?.at("ext")) ?: return this
            val (from, size) = form?.at("chOff") to form?.at("chExt")
            val x = place.width / (size?.number("cx")?.takeIf { it > 0 } ?: return this)
            val y = place.height / (size.number("cy")?.takeIf { it > 0 } ?: return this)
            return Frame(x, y, place.left - (from?.number("x") ?: 0f) * x, place.top - (from?.number("y") ?: 0f) * y)
        }
    }

    /** [showsHolders]: a layout has places where the slide puts its own things, and nobody sees them. */
    fun read(showsHolders: Boolean): List<Thing> = layer.things?.let { inside(it, Frame(), showsHolders) }.orEmpty()

    private fun inside(
        place: Tag,
        frame: Frame,
        showsHolders: Boolean,
        depth: Int = 0,
    ): List<Thing> =
        place.inside.flatMap { tag ->
            when {
                !showsHolders && SlideLayers.holderOf(tag) != null -> emptyList()
                tag.inside
                    .firstOrNull()
                    ?.at("cNvPr")
                    ?.let { it["hidden"] != null && it.isOn("hidden") } == true ->
                    emptyList()
                tag.name == "sp" || tag.name == "cxnSp" -> listOfNotNull(shape(tag, frame))
                tag.name == "pic" -> listOfNotNull(shape(tag, frame))
                tag.name == "grpSp" && depth < DEEPEST ->
                    inside(tag, frame.within(tag.at("grpSpPr")), showsHolders, depth + 1)
                tag.name == "graphicFrame" -> graphic(tag, frame, showsHolders)
                tag.name == "AlternateContent" ->
                    (tag.at("Choice") ?: tag.at("Fallback"))?.let { inside(it, frame, showsHolders, depth) }.orEmpty()
                else -> emptyList()
            }
        }

    private fun shape(
        tag: Tag,
        frame: Frame,
    ): Thing? {
        val under = layers.under(tag)
        val facts = (listOf(tag) + under).mapNotNull { it.at("spPr") }
        val form = facts.firstNotNullOfOrNull { it.at("xfrm") }
        val place = frame.place(form?.at("off"), form?.at("ext")) ?: return null
        val style = tag.at("style")
        val fill =
            tag.at("blipFill")?.let(fills::shot)
                ?: facts.firstNotNullOfOrNull { fills.inside(it) }
                ?: fills.styled(style)
        val isLine = tag.name == "cxnSp"
        val own = facts.firstNotNullOfOrNull { it.at("custGeom") }
        val preset = facts.firstNotNullOfOrNull { it.at("prstGeom") }
        val look =
            ThingLook(
                preset?.get("prst") ?: if (isLine) "line" else "rect",
                preset
                    ?.at("avLst", "gd")
                    ?.get("fmla")
                    ?.removePrefix("val ")
                    ?.toFloatOrNull()
                    ?.div(WHOLE),
                own?.let(::pathOf).orEmpty(),
                fill.takeUnless { it === SlideFills.NOTHING || isLine },
                facts.firstNotNullOfOrNull { fills.rim(it, style) },
                (form?.number("rot") ?: 0f) / SlideFills.ANGLE,
                form?.get("flipH") != null && form.isOn("flipH"),
                form?.get("flipV") != null && form.isOn("flipV"),
            )
        return Thing(place, look, tag.at("txBody")?.let { words.of(it, tag, under) })
    }

    private fun pathOf(form: Tag): List<Stroke> =
        form.at("pathLst")?.all("path").orEmpty().flatMap { path ->
            val wide = path.number("w")?.takeIf { it > 0 } ?: return@flatMap emptyList()
            val high = path.number("h")?.takeIf { it > 0 } ?: return@flatMap emptyList()
            path.inside.mapNotNull { step ->
                val points =
                    step.all("pt").flatMap { listOf((it.number("x") ?: 0f) / wide, (it.number("y") ?: 0f) / high) }
                STEPS[step.name]?.takeIf { points.size == it.second * 2 }?.let { Stroke(it.first, points) }
            }
        }

    private fun graphic(
        tag: Tag,
        frame: Frame,
        showsHolders: Boolean,
    ): List<Thing> {
        val form = tag.at("xfrm") ?: layers.under(tag).firstNotNullOfOrNull { it.at("spPr", "xfrm") }
        val place = frame.place(form?.at("off"), form?.at("ext")) ?: return emptyList()
        val data = tag.at("graphic", "graphicData") ?: return emptyList()
        data.at("tbl")?.let { return listOf(Thing(place, table = boards.read(it, tag, place))) }
        val chart = data.at("chart")?.get("r:id")?.let(layer.links::get)
        if (chart != null) {
            val read = parcel.tree(chart.way)?.let { ChartReader(layers).read(it) } ?: return emptyList()
            return listOf(Thing(place, chart = read))
        }
        data.at("relIds")?.let { return smart(it, place) }
        // A file of another app, with a picture of how it looked there
        return inside(
            Tag("").also {
                it.inside +=
                    data.deep().filter { one ->
                        one.name == "pic"
                    }
            },
            frame,
            showsHolders,
        )
    }

    /** PowerPoint keeps beside its diagrams how it drew them last. */
    private fun smart(
        ids: Tag,
        place: Place,
    ): List<Thing> {
        val data = ids["r:dm"]?.let(layer.links::get)?.let { parcel.tree(it.way) } ?: return emptyList()
        val drawn =
            data
                .deep()
                .firstOrNull { it.name == "dataModelExt" }
                ?.get("relId")
                ?.let(layer.links::get)
        val tree = drawn?.let { parcel.tree(it.way) }?.at("spTree") ?: return emptyList()
        val frame = Frame(left = place.left, top = place.top)
        return inside(tree, frame, showsHolders = true)
    }

    private companion object {
        const val WHOLE = 100_000f
        const val DEEPEST = 20
        val STEPS =
            mapOf(
                "moveTo" to ('M' to 1),
                "lnTo" to ('L' to 1),
                "cubicBezTo" to ('C' to 3),
                "close" to ('Z' to 0),
            )
    }
}
