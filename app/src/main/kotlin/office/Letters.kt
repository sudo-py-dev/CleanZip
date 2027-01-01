package com.cleanfolder.app.office

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Says where words lead to. It does not change how they look. */
internal class LinkSpan(
    val address: String,
)

/** Lays words out on a canvas: on slides, in cells and on paper. */
internal object Letters {
    private const val RAISED = 0.65f

    /** Sizes are whole numbers in Android, so all of it is laid out this much bigger, and drawn smaller. */
    const val FINE = 8f

    /** [unit]: the size in the ink is so many points. */
    fun spanned(
        bits: List<Bit>,
        unit: Float = 1f,
        /** A chosen or found place must be where it is in the text, so nothing is added here. */
        linkColor: Int? = null,
    ): CharSequence {
        val text = SpannableStringBuilder()
        bits.forEach { bit ->
            val start = text.length
            text.append(bit.text)
            spansOf(bit.ink, unit, linkColor).forEach {
                text.setSpan(it, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return text
    }

    private fun spansOf(
        ink: Ink,
        unit: Float,
        linkColor: Int?,
    ): List<Any> {
        val size = ink.size * unit * FINE * if (ink.raise == 0) 1f else RAISED
        val color = ink.color ?: linkColor?.takeIf { ink.link != null }
        return listOfNotNull(
            AbsoluteSizeSpan(size.roundToInt().coerceAtLeast(1)),
            styleOf(ink.isBold, ink.isItalic).takeIf { it != Typeface.NORMAL }?.let(::StyleSpan),
            UnderlineSpan().takeIf { ink.isUnderlined || (linkColor != null && ink.link != null) },
            StrikethroughSpan().takeIf { ink.isStruck },
            color?.let(::ForegroundColorSpan),
            ink.back?.let(::BackgroundColorSpan),
            ink.link?.let(::LinkSpan),
            when {
                ink.raise > 0 -> SuperscriptSpan()
                ink.raise < 0 -> SubscriptSpan()
                else -> null
            },
        )
    }

    fun styleOf(
        isBold: Boolean,
        isItalic: Boolean,
    ) = (if (isBold) Typeface.BOLD else 0) or (if (isItalic) Typeface.ITALIC else 0)

    fun paint(
        size: Float,
        color: Int = Tones.BLACK,
        style: Int = Typeface.NORMAL,
    ) = TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = size * FINE
        this.color = color
        typeface = if (style == Typeface.NORMAL) Typeface.DEFAULT else Typeface.create(Typeface.DEFAULT, style)
    }

    /** [width] is in points. */
    @SuppressLint("InlinedApi") // why: Android 8 knows the same numbers, under another name
    fun layout(
        text: CharSequence,
        paint: TextPaint,
        width: Float,
        side: Side = Side.START,
        isRtl: Boolean? = null,
        high: Float = 1f,
        mostLines: Int = Int.MAX_VALUE,
    ): StaticLayout {
        val align =
            when (side) {
                Side.CENTER -> Layout.Alignment.ALIGN_CENTER
                Side.END -> Layout.Alignment.ALIGN_OPPOSITE
                Side.START, Side.BOTH -> Layout.Alignment.ALIGN_NORMAL
            }
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, ceil(width * FINE).toInt().coerceAtLeast(1))
            .setAlignment(align)
            .setTextDirection(directionOf(isRtl))
            .setLineSpacing(0f, high.coerceIn(0.5f, 4f))
            .setIncludePad(false)
            .setMaxLines(mostLines)
            .setJustificationMode(
                if (side == Side.BOTH) {
                    LineBreaker.JUSTIFICATION_MODE_INTER_WORD
                } else {
                    LineBreaker.JUSTIFICATION_MODE_NONE
                },
            ).build()
    }

    private fun directionOf(isRtl: Boolean?): TextDirectionHeuristic =
        when (isRtl) {
            true -> TextDirectionHeuristics.RTL
            false -> TextDirectionHeuristics.LTR
            null -> TextDirectionHeuristics.FIRSTSTRONG_LTR
        }

    /** How wide the longest line wants to be, in points. */
    fun width(
        text: CharSequence,
        paint: TextPaint,
    ) = Layout.getDesiredWidth(text, paint) / FINE
}
