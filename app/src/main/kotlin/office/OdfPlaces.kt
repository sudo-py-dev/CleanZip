package com.cleanfolder.app.office

import kotlin.math.cos
import kotlin.math.sin

/** Where a thing stands on a slide of an ODP. */
internal object OdfPlaces {
    private val TURNED = Regex("rotate\\s*\\(([^ )]+)\\)")
    private val MOVED = Regex("translate\\s*\\(([^ )]+)[ ,]+([^ )]+)\\)")

    fun placeOf(tag: Tag): Place? {
        // What is turned has its place in there
        val moved = MOVED.find(tag["transform"].orEmpty())?.groupValues
        val x = OdfStyles.pointsOf(tag["x"] ?: moved?.get(1)) ?: return null
        val y = OdfStyles.pointsOf(tag["y"] ?: moved?.get(2)) ?: return null
        val wide = OdfStyles.pointsOf(tag["width"]) ?: return null
        val high = OdfStyles.pointsOf(tag["height"]) ?: return null
        // It is turned around its corner here, and around its middle everywhere else
        val turn = -turnOf(tag)
        val (across, down) = (cos(turn) * wide - sin(turn) * high) / 2 to (sin(turn) * wide + cos(turn) * high) / 2
        return Place(x + across - wide / 2, y + down - high / 2, wide, high)
    }

    fun turnOf(tag: Tag) =
        TURNED
            .find(tag["transform"].orEmpty())
            ?.groupValues
            ?.get(1)
            ?.toFloatOrNull() ?: 0f
}
