package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

/** A picture of a [part] of a page, in its points. */
internal class Sharp(
    val picture: Bitmap,
    val part: Rect,
)

/** The colors on a page. */
internal class LeafInk(
    isDark: Boolean,
) {
    val paper = if (isDark) DARK else Color.White

    /** On dark paper it makes the page lighter. */
    val found get() = FOUND.copy(alpha = SOFT)
    val foundNow get() = NOW.copy(alpha = STRONG)
    val chosen get() = handle.copy(alpha = SOFT)
    val handle = if (isDark) LIGHT_BLUE else BLUE

    /** Light becomes dark, and every color stays the color that it is. */
    val filter =
        if (isDark) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.468f,
                        -1.167f,
                        -0.118f,
                        0f,
                        235f,
                        -0.348f,
                        -0.351f,
                        -0.118f,
                        0f,
                        235f,
                        -0.348f,
                        -1.167f,
                        0.699f,
                        0f,
                        235f,
                        0f,
                        0f,
                        0f,
                        1f,
                        0f,
                    ),
                ),
            )
        } else {
            null
        }

    private companion object {
        val DARK = Color(0xFF1B1B1B)
        val BLUE = Color(0xFF2747D9)
        val LIGHT_BLUE = Color(0xFF8FA3FF)
        val FOUND = Color(0xFFFFC400)
        val NOW = Color(0xFFFF7A00)
        const val SOFT = 0.35f
        const val STRONG = 0.55f
    }
}

/** Puts the [picture] into this [place]. Both sides end on whole pixels, so there is no line between two of them. */
internal fun DrawScope.place(
    picture: Bitmap,
    place: Rect,
    ink: LeafInk,
) {
    val left = floor(place.left).toInt()
    val top = floor(place.top).toInt()
    drawImage(
        picture.asImageBitmap(),
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(ceil(place.right).toInt() - left, ceil(place.bottom).toInt() - top),
        colorFilter = ink.filter,
    )
}

/** [areas] are in the points of the page, which begins at [from] and is this [scale]. */
internal fun DrawScope.mark(
    areas: List<Rect>,
    from: Offset,
    scale: Float,
    color: Color,
) = areas.forEach { area ->
    val place = area * scale
    drawRoundRect(color, from + place.topLeft, place.size, CornerRadius(ROUND.dp.toPx()))
}

/** What a finger pulls to choose more words, or less. */
internal fun DrawScope.handle(
    at: Offset,
    color: Color,
) {
    val radius = RADIUS.dp.toPx()
    drawCircle(color, radius, at + Offset(0f, radius))
}

internal operator fun Rect.times(scale: Float) = Rect(topLeft * scale, size * scale)

internal const val RADIUS = 9
private const val ROUND = 2
