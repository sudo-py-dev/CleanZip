package com.cleanfolder.app.office

/** Rows of an RTF. They only say where each cell ends, so a wide one is seen when all rows are there. */
internal class RtfTable {
    private class Row(
        val cells: List<Cell>,
        val edges: List<Int>,
    )

    private val rows = ArrayList<Row>()
    val size get() = rows.size

    fun add(
        cells: List<Cell>,
        edges: List<Int>,
    ) {
        rows += Row(cells, edges)
    }

    /** Null: there is none. */
    fun end(): Part.Table? {
        if (rows.isEmpty()) return null
        val all = rows.toList()
        rows.clear()
        val isSound = all.all { it.cells.size == it.edges.size && it.edges == it.edges.sorted() }
        val edges = if (isSound) all.flatMap { it.edges }.toSortedSet().apart() else emptyList()
        if (edges.isEmpty() || edges.size > MOST) {
            return Part.Table(all.map { it.cells }, List(all.maxOf { it.cells.size }) { 1f })
        }
        val cells =
            all.map { row ->
                val ends = row.edges.map { edge -> edges.indexOfLast { it <= edge } + 1 }
                row.cells.zip(
                    ends.zip(listOf(0) + ends) { end, start -> (end - start).coerceAtLeast(1) },
                ) { cell, span ->
                    Cell(cell.parts, span, cell.back)
                }
            }
        return Part.Table(
            cells,
            edges.zip(listOf(0) + edges) { end, start -> (end - start).coerceAtLeast(1).toFloat() },
        )
    }

    /** Two edges that nobody could tell apart are one. */
    private fun Iterable<Int>.apart() =
        fold(emptyList<Int>()) { all, edge -> if (all.isNotEmpty() && edge - all.last() < NEAR) all else all + edge }

    private companion object {
        const val NEAR = 60
        const val MOST = 64
    }
}

/** An RTF says each size in points. The one that most letters have becomes the usual one. */
internal fun Story.evened(): Story {
    val sizes = HashMap<Float, Int>()
    parts.forEach { part -> part.bits().forEach { sizes[it.ink.size] = (sizes[it.ink.size] ?: 0) + it.text.length } }
    val usual = sizes.maxByOrNull { it.value }?.key ?: return this
    return if (usual == 1f) this else Story(parts.map { it.by(usual) }, isCut, isBare)
}

private fun Part.bits(): List<Bit> =
    when (this) {
        is Part.Line -> bits
        is Part.Table -> rows.flatMap { row -> row.flatMap { cell -> cell.parts.flatMap { it.bits() } } }
        is Part.Shot -> emptyList()
    }

private fun Part.by(usual: Float): Part =
    when (this) {
        is Part.Line ->
            Part.Line(
                bits.map {
                    it.copy(ink = it.ink.copy(size = it.ink.size / usual))
                },
                level,
                mark,
                depth,
                side,
                isRtl,
            )
        is Part.Table ->
            Part.Table(
                rows.map { row ->
                    row.map { cell -> Cell(cell.parts.map { it.by(usual) }, cell.span, cell.back) }
                },
                widths,
                isRtl,
            )
        is Part.Shot -> this
    }
