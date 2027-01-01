package com.cleanfolder.app.office

import android.graphics.Canvas

/** Puts an open file on paper. All sizes are in points. */
interface Press {
    /** Gives how many pages it needs on paper of this size. */
    fun lay(
        width: Float,
        height: Float,
    ): Int

    fun draw(
        page: Int,
        canvas: Canvas,
    )
}

/** One slide on each page, as big as it fits. */
internal class SlidePress(
    private val slides: SlidesPdf,
) : Press {
    private var paper = 1f to 1f // why: a person can choose another one

    override fun lay(
        width: Float,
        height: Float,
    ): Int {
        paper = width to height
        return slides.pages
    }

    override fun draw(
        page: Int,
        canvas: Canvas,
    ) {
        val (width, height) = paper
        val size = slides.size(page)
        val scale = minOf((width - MARGIN * 2) / size.width, (height - MARGIN * 2) / size.height)
        canvas.translate((width - size.width * scale) / 2, (height - size.height * scale) / 2)
        canvas.scale(scale, scale)
        slides.draw(page, canvas)
    }

    private companion object {
        const val MARGIN = 18f
    }
}
