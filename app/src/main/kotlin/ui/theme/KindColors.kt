package com.cleanzip.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Of the icons of files. They are read on a light and on a dark page. */
object KindColors {
    val picture = Color(0xFF1D9A6C)
    val movie = Color(0xFF8A63E8)
    val music = Color(0xFFD07A1F)
    val pdf = Color(0xFFD6484F)
    val words = Color(0xFF2F74DE)
    val table = Color(0xFF1E8E4E)
    val slides = Color(0xFFDB6232)
    val book = Color(0xFFA06A3C)
    val code = Color(0xFF1E93A6)
    val app = Color(0xFF4F9A3C)
    val archive = Color(0xFF3F5FEA)

    val cache = Color(0xFF1E93A6)

    /** What fills the phone and is no file to look at. */
    val apps = Color(0xFF6F7FA8)
    val rest = Color(0xFFB08968)
    val bin = Color(0xFF9AA3B8)

    /** On the cobalt bar, in both themes. */
    val onBar = Color(0xFF7BDCB0)

    /** Under the play mark, on any picture. */
    val shade = Color(0xB3000000)
    val onShade = Color.White
    val other = Color(0xFF7584AC)
}

/** Of the pieces of a text that a machine reads, on a light and on a dark page. */
data class InkColors(
    val word: Color,
    val string: Color,
    val number: Color,
    val remark: Color,
    /** Behind the line with the cursor. */
    val line: Color,
    /** Behind what was found, and behind the one that is shown now. */
    val found: Color,
    val foundNow: Color,
)

internal val LightInk =
    InkColors(
        word = Color(0xFF2747D9),
        string = Color(0xFF0B7A50),
        number = Color(0xFF9A4F00),
        remark = Color(0xFF5A6380),
        line = Color(0xFFE1E7FA),
        found = Color(0xFFFFE9A8),
        foundNow = Color(0xFFFFC23D),
    )

internal val DarkInk =
    InkColors(
        word = Color(0xFFAFC0FF),
        string = Color(0xFF7BDCB0),
        number = Color(0xFFFFC27A),
        remark = Color(0xFFA7B0CE),
        line = Color(0xFF232B47),
        found = Color(0xFF5B4A12),
        foundNow = Color(0xFF8F6E00),
    )

val LocalInk = staticCompositionLocalOf { LightInk }
