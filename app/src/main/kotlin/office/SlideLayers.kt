package com.cleanfolder.app.office

/** A slide lies on its layout, and that lies on its master. What one does not say, the next one does. */
internal class SlideLayers(
    val slide: Layer,
    val layout: Layer?,
    val master: Layer?,
    val tones: Tones,
    theme: Tag?,
    val themeLinks: Map<String, Parcel.Link>,
    /** How words look that nobody says anything about. */
    val usual: Tag?,
    /** The first one is 1. */
    val number: Int,
) {
    class Layer(
        val tree: Tag,
        val links: Map<String, Parcel.Link>,
    ) {
        val things get() = tree.at("cSld", "spTree")

        val waiting by lazy {
            things
                ?.deep()
                .orEmpty()
                .filter { it.name == "sp" || it.name == "pic" }
                .filter {
                    holderOf(
                        it,
                    ) != null
                }.toList()
        }
    }

    /** The names of colors on this slide. */
    val names: Map<String, String> =
        (slide.tree.at("clrMapOvr", "overrideClrMapping") ?: master?.tree?.at("clrMap")).let { map ->
            NAMES.mapNotNull { name -> map?.get(name)?.let { name to it } }.toMap()
        }

    private val styles = theme?.at("themeElements", "fmtScheme")

    /** What a style of the theme with this number looks like. */
    fun fillStyle(number: Int): Tag? =
        if (number > BACKS) {
            styles?.at("bgFillStyleLst")?.inside?.getOrNull(number - BACKS - 1)
        } else {
            styles?.at("fillStyleLst")?.inside?.getOrNull(number - 1)
        }

    fun lineStyle(number: Int): Tag? = styles?.at("lnStyleLst")?.inside?.getOrNull(number - 1)

    /** The same place on the layout and on the master. The nearest one is the first. */
    fun under(shape: Tag): List<Tag> {
        val holder = holderOf(shape) ?: return emptyList()
        val kind = holder["type"] ?: "obj"
        val near =
            layout?.waiting?.let { all ->
                all.firstOrNull { holder["idx"] != null && holderOf(it)?.get("idx") == holder["idx"] }
                    ?: all.firstOrNull { (holderOf(it)?.get("type") ?: "obj") == kind }
            }
        val wanted = groupOf(near?.let { holderOf(it)?.get("type") } ?: kind)
        val far = master?.waiting?.firstOrNull { groupOf(holderOf(it)?.get("type") ?: "obj") == wanted }
        return listOfNotNull(near, far)
    }

    /** What the master says for all titles, all texts or all others. */
    fun styleFor(shape: Tag): Tag? {
        val kind = holderOf(shape)?.let { groupOf(it["type"] ?: "obj") }
        val name =
            if (kind == "title") {
                "titleStyle"
            } else if (kind == "body") {
                "bodyStyle"
            } else {
                "otherStyle"
            }
        return master?.tree?.at("txStyles", name)
    }

    companion object {
        private const val BACKS = 1_000
        private val NAMES =
            listOf("bg1", "tx1", "bg2", "tx2", "hlink", "folHlink") + (1..6).map { "accent$it" }

        /** Null: the shape stands for itself. */
        fun holderOf(shape: Tag): Tag? = shape.inside.firstOrNull { it.name.startsWith("nv") }?.at("nvPr", "ph")

        private fun groupOf(kind: String) =
            when (kind) {
                "title", "ctrTitle" -> "title"
                "dt", "ftr", "sldNum" -> kind
                else -> "body"
            }
    }
}
