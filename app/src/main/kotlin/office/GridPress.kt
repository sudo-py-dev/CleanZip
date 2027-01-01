package com.cleanfolder.app.office

import android.graphics.Canvas

/** One sheet on paper, as wide as the page. A very wide one goes on beside, or nobody could read it. */
internal class GridPress(
    grid: Grid,
) : Press {
    private val sizes = GridSizes(grid)
    private val paint = GridPaint(sizes, PaperInk(false))
    private val merged = grid.shape.merged
    private val rows = maxOf(grid.rows, merged.maxOfOrNull { it.bottom + 1 } ?: 0, 1).coerceAtMost(sizes.rows)
    private val columns = maxOf(grid.columns, merged.maxOfOrNull { it.right + 1 } ?: 0, 1).coerceAtMost(sizes.columns)
    private var areas = emptyList<Area>() // why: another paper needs other pages
    private var scale = 1f // why: the same

    override fun lay(
        width: Float,
        height: Float,
    ): Int {
        val (wide, high) = width - MARGIN * 2 to height - MARGIN * 2
        scale = (wide / sizes.start(columns)).coerceIn(SMALLEST, POINT)
        val across = cut(columns, wide / scale, sizes::start)
        val down = cut(rows, high / scale, sizes::top)
        areas = across.flatMap { x -> down.map { y -> Area(y.first, x.first, y.last, x.last) } }
        return areas.size
    }

    /** As many as fit, and always one. */
    private fun cut(
        count: Int,
        room: Float,
        at: (Int) -> Float,
    ): List<IntRange> {
        val parts = ArrayList<IntRange>()
        var first = 0 // why: each part begins where the last one ended
        for (next in 1..count) {
            if (next < count && at(next + 1) - at(first) <= room) continue
            parts += first until next
            first = next
        }
        return parts
    }

    override fun draw(
        page: Int,
        canvas: Canvas,
    ) {
        val area = areas[page]
        val box = sizes.box(area)
        canvas.translate(MARGIN, MARGIN)
        canvas.scale(scale, scale)
        canvas.translate(-box.left, -box.top)
        canvas.clipRect(box)
        paint.draw(canvas, area)
    }

    private companion object {
        const val MARGIN = 28f

        /** So many points has a dot. */
        const val POINT = 0.75f
        const val SMALLEST = 0.35f
    }
}
