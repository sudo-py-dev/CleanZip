package com.cleanfolder.app.office

import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** The colors of a theme, which Excel and PowerPoint call by names. */
class Tones(
    theme: Tag?,
) {
    private val byName =
        theme
            ?.at("themeElements", "clrScheme")
            ?.inside
            .orEmpty()
            .mapNotNull { tag ->
                val own = tag.at("srgbClr")?.get("val") ?: tag.at("sysClr")?.get("lastClr")
                colorOf(own)?.let { tag.name to it }
            }.toMap()

    fun named(name: String): Int? = byName[name] ?: USUAL[name]

    /** Excel counts them, and begins with light and dark the other way round. */
    fun numbered(number: Int): Int? = ORDER.getOrNull(number)?.let(::named)

    /** As in PowerPoint. [names] turns the names of a slide into those of the theme. */
    fun of(
        color: Tag?,
        names: Map<String, String> = emptyMap(),
        /** What the style of a shape puts in the place of a color without a name. */
        own: Int? = null,
    ): Int? {
        val base =
            when (color?.name) {
                "srgbClr" -> colorOf(color["val"])
                "sysClr" -> colorOf(color["lastClr"])
                "prstClr" -> WORDS[color["val"]]
                "schemeClr" ->
                    color["val"]?.let { if (it == "phClr") own else named(names[it] ?: ALIASES[it] ?: it) }
                else -> null
            } ?: return null
        return color?.inside.orEmpty().fold(base) { now, change -> changed(now, change) }
    }

    private fun changed(
        color: Int,
        change: Tag,
    ): Int {
        val part = (change.number("val") ?: return color) / WHOLE
        return when (change.name) {
            "lumMod" -> light(color) { it * part }
            "lumOff" -> light(color) { it + part }
            "tint" -> ColorUtils.blendARGB(WHITE, color, part.coerceIn(0f, 1f))
            "shade" -> ColorUtils.blendARGB(BLACK, color, part.coerceIn(0f, 1f))
            "alpha" -> ColorUtils.setAlphaComponent(color, (part * 255).roundToInt().coerceIn(0, 255))
            else -> color
        }
    }

    companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        private const val WHOLE = 100_000f
        private val ORDER =
            listOf("lt1", "dk1", "lt2", "dk2") + (1..6).map { "accent$it" } + listOf("hlink", "folHlink")
        private val ALIASES = mapOf("bg1" to "lt1", "tx1" to "dk1", "bg2" to "lt2", "tx2" to "dk2")
        private val USUAL =
            mapOf(
                "lt1" to WHITE,
                "dk1" to BLACK,
                "lt2" to 0xFFE7E6E6.toInt(),
                "dk2" to 0xFF44546A.toInt(),
                "accent1" to 0xFF4472C4.toInt(),
                "accent2" to 0xFFED7D31.toInt(),
                "accent3" to 0xFFA5A5A5.toInt(),
                "accent4" to 0xFFFFC000.toInt(),
                "accent5" to 0xFF5B9BD5.toInt(),
                "accent6" to 0xFF70AD47.toInt(),
                "hlink" to 0xFF0563C1.toInt(),
            )
        private val WORDS =
            mapOf(
                "white" to WHITE,
                "black" to BLACK,
                "red" to 0xFFFF0000.toInt(),
                "green" to 0xFF008000.toInt(),
                "blue" to 0xFF0000FF.toInt(),
                "yellow" to 0xFFFFFF00.toInt(),
                "gray" to 0xFF808080.toInt(),
                "orange" to 0xFFFFA500.toInt(),
            )

        private fun light(
            color: Int,
            change: (Float) -> Float,
        ): Int {
            val parts = FloatArray(3)
            ColorUtils.colorToHSL(color, parts)
            parts[2] = change(parts[2]).coerceIn(0f, 1f)
            return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(parts), color ushr 24)
        }

        /** As in Excel: below 0 it is darker, above 0 lighter. */
        fun tinted(
            color: Int,
            by: Float,
        ) = light(color) { if (by < 0) it * (1 + by) else it * (1 - by) + by }
    }
}
