package com.cleanfolder.app.write

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.view.View
import androidx.compose.ui.graphics.toArgb
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.theme.InkColors

/** What [Pen] looks like. */
data class PenLook(
    val text: Int,
    val quiet: Int,
    val accent: Int,
    val ink: InkColors,
    val look: TextLook,
    /** The empty space around the text, in pixels. */
    val space: Int,
)

/** The number of each line beside the text, and the color behind the line with the cursor. */
internal class PenNumbers(
    private val pen: Pen,
    private val script: Script,
) {
    private val number = Paint(Paint.ANTI_ALIAS_FLAG)
    private val back = Paint()
    private var space = 0 // why: Compose says it once the page is there
    private var sides = 0 to 0 // why: more numbers need more room, and the other direction the other side
    private val isRight get() = pen.layoutDirection == View.LAYOUT_DIRECTION_RTL

    fun look(look: PenLook) {
        space = look.space
        number.color = look.quiet
        number.textSize = pen.textSize * SMALLER
        number.typeface = pen.typeface
        back.color = look.ink.line.toArgb()
        makeRoom()
    }

    /** The numbers stand where a line begins. */
    fun makeRoom() {
        if (space == 0) return
        val digits =
            script.lineStarts.size
                .toString()
                .length
                .coerceAtLeast(2)
        val room = (number.measureText("0") * digits).toInt() + space * 2
        val next = if (isRight) space to room else room to space
        // Android tells the direction again after each new space
        if (sides == next) return
        sides = next
        pen.setPadding(next.first, space, next.second, space)
    }

    fun draw(
        canvas: Canvas,
        layout: Layout,
        rows: IntRange,
    ) {
        val cursor = if (pen.isFocused) script.lineAt(pen.selectionEnd.coerceAtLeast(0)) else -1
        number.textAlign = if (isRight) Paint.Align.LEFT else Paint.Align.RIGHT
        val left = pen.scrollX.toFloat()
        val x = left + if (isRight) pen.width - pen.paddingRight + space else pen.paddingLeft - space
        val y = pen.paddingTop.toFloat()
        for (row in rows) {
            val start = layout.getLineStart(row)
            val line = script.lineAt(start)
            if (line == cursor) {
                canvas.drawRect(left, layout.getLineTop(row) + y, left + pen.width, layout.getLineBottom(row) + y, back)
            }
            if (script.lineStarts[line] == start) {
                canvas.drawText("${line + 1}", x, layout.getLineBaseline(row) + y, number)
            }
        }
    }

    private companion object {
        const val SMALLER = 0.8f
    }
}
