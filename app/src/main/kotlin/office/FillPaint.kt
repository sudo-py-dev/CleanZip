package com.cleanfolder.app.office

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.withClip
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Fills a form with a color, with colors that go over into each other, or with a picture. */
internal class FillPaint(
    private val picture: (String) -> Bitmap?,
) {
    fun draw(
        canvas: Canvas,
        path: Path,
        fill: Fill,
        wide: Float,
        high: Float,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (fill) {
            is Fill.Plain -> canvas.drawPath(path, paint.apply { color = fill.color })
            is Fill.Fade -> canvas.drawPath(path, paint.apply { shader = fade(fill, wide, high) })
            is Fill.Shot -> {
                val shot = picture(fill.way) ?: return
                if (fill.isRepeated) {
                    val many = BitmapShader(shot, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                    many.setLocalMatrix(Matrix().apply { setScale(DOT, DOT) })
                    return canvas.drawPath(path, paint.apply { shader = many })
                }
                val (left, top, right, bottom) = fill.cut
                val from =
                    Rect(
                        (shot.width * left).toInt(),
                        (shot.height * top).toInt(),
                        (shot.width * (1 - right)).toInt(),
                        (shot.height * (1 - bottom)).toInt(),
                    )
                canvas.withClip(path) { canvas.drawBitmap(shot, from, RectF(0f, 0f, wide, high), paint) }
            }
        }
    }

    private fun fade(
        fill: Fill.Fade,
        wide: Float,
        high: Float,
    ): Shader {
        val colors = fill.colors.map { it.second }.toIntArray()
        val places = fill.colors.map { it.first }.toFloatArray()
        fill.middle?.let { (x, y) ->
            val far = hypot(maxOf(x, 1 - x) * wide, maxOf(y, 1 - y) * high).coerceAtLeast(1f)
            return RadialGradient(x * wide, y * high, far, colors, places, Shader.TileMode.CLAMP)
        }
        val angle = Math.toRadians(fill.angle.toDouble())
        val (x, y) = (cos(angle) * wide / 2).toFloat() to (sin(angle) * high / 2).toFloat()
        return LinearGradient(
            wide / 2 - x,
            high / 2 - y,
            wide / 2 + x,
            high / 2 + y,
            colors,
            places,
            Shader.TileMode.CLAMP,
        )
    }

    private companion object {
        /** In points, when an inch has 96 of them. */
        const val DOT = 0.75f
    }
}
