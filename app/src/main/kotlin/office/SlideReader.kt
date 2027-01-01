package com.cleanfolder.app.office

import java.io.IOException

/** Reads a PPTX. */
class SlideReader(
    private val parcel: Parcel,
) {
    private val main =
        parcel
            .links("")
            .values
            .firstOrNull { it.kind == "officeDocument" }
            ?.way ?: "ppt/presentation.xml"
    private val tree = parcel.tree(main) ?: throw IOException()
    private val ways =
        parcel.links(main).let { links ->
            tree
                .at("sldIdLst")
                ?.all("sldId")
                .orEmpty()
                .mapNotNull { links[it["r:id"]]?.way }
                .take(MOST)
        }
    private val layers = HashMap<String, SlideLayers.Layer?>()
    private val themes = HashMap<String, Tag?>()

    fun read(): Show {
        if (ways.isEmpty()) throw IOException()
        val size = tree.at("sldSz")
        val wide = (size?.number("cx") ?: WIDTH) / WordReader.EMU
        val high = (size?.number("cy") ?: HEIGHT) / WordReader.EMU
        if (wide !in SIZES || high !in SIZES) throw IOException()
        return Show(wide, high, ways.size) { slide(ways[it], it + 1) }
    }

    private fun layerAt(way: String?): SlideLayers.Layer? {
        if (way == null) return null
        return layers.getOrPut(way) { parcel.tree(way)?.let { SlideLayers.Layer(it, parcel.links(way)) } }
    }

    private fun SlideLayers.Layer?.next(kind: String) =
        this
            ?.links
            ?.values
            ?.firstOrNull { it.kind == kind }
            ?.way

    private fun slide(
        way: String,
        number: Int,
    ): Slide {
        val own = parcel.tree(way)?.let { SlideLayers.Layer(it, parcel.links(way)) } ?: throw IOException()
        val layout = layerAt(own.next("slideLayout"))
        val master = layerAt(layout.next("slideMaster"))
        val themeWay = master.next("theme")
        val theme = themeWay?.let { themes.getOrPut(it) { parcel.tree(it) } }
        val links = themeWay?.let(parcel::links).orEmpty()
        val all = SlideLayers(own, layout, master, Tones(theme), theme, links, tree.at("defaultTextStyle"), number)
        val showsLayout = own.tree["showMasterSp"] == null || own.tree.isOn("showMasterSp")
        val showsMaster = showsLayout && (layout?.tree?.get("showMasterSp") == null || layout.tree.isOn("showMasterSp"))
        val below = listOfNotNull(master?.takeIf { showsMaster }, layout?.takeIf { showsLayout })
        val things =
            below.flatMap { SlideShapes(all, it, parcel).read(showsHolders = false) } +
                SlideShapes(all, own, parcel).read(showsHolders = true)
        return Slide(back(all), things)
    }

    private fun back(all: SlideLayers): Fill? =
        listOfNotNull(all.slide, all.layout, all.master).firstNotNullOfOrNull { layer ->
            val back = layer.tree.at("cSld", "bg")
            val fills = SlideFills(all, layer.links)
            val ref = back?.at("bgRef")
            fills.inside(back?.at("bgPr"))
                ?: ref?.whole("idx")?.let(all::fillStyle)?.let { fills.of(it, fills.color(ref)) }
                ?: fills.color(ref)?.let(Fill::Plain)
        }

    private companion object {
        const val MOST = 3_000

        /** As PowerPoint did it for many years. */
        const val WIDTH = 9_144_000f
        const val HEIGHT = 6_858_000f
        val SIZES = 20f..5_000f
    }
}
