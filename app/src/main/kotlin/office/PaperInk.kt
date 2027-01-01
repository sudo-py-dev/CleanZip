package com.cleanfolder.app.office

import androidx.core.graphics.ColorUtils

/** The colors on a page of Word or Excel. On dark paper light becomes dark, and every color stays the color that it is. */
internal class PaperInk(
    private val isDark: Boolean,
) {
    val paper = if (isDark) 0xFF1B1B1B.toInt() else Tones.WHITE
    val letters = if (isDark) 0xFFEBEBEB.toInt() else 0xFF1A1A1A.toInt()
    val quiet = if (isDark) 0xFFA8A8A8.toInt() else 0xFF5F6368.toInt()
    val line = if (isDark) 0xFF3A3A3A.toInt() else 0xFFD9DCE3.toInt()

    /** Behind the letters and the numbers of a table. */
    val head = if (isDark) 0xFF262626.toInt() else 0xFFF1F3F8.toInt()
    val link = if (isDark) 0xFF8FA3FF.toInt() else 0xFF2747D9.toInt()
    val chosen = (link and NO_ALPHA) or SOFT
    val found = 0x80FFC400.toInt()
    val foundNow = 0xC0FF7A00.toInt()

    fun of(color: Int): Int {
        if (!isDark) return color
        val parts = FloatArray(3).also { ColorUtils.colorToHSL(color, it) }
        parts[2] = DARKEST + (1 - parts[2]) * (LIGHTEST - DARKEST)
        return ColorUtils.HSLToColor(parts)
    }

    private companion object {
        const val NO_ALPHA = 0xFFFFFF
        const val SOFT = 0x30000000
        const val DARKEST = 0.106f
        const val LIGHTEST = 0.92f
    }
}
