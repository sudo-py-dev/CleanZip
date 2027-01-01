package com.cleanfolder.app.office

/** Reads a chart of LibreOffice. It has its numbers with it, as a small table. */
internal object OdfChart {
    private const val MOST = 2_000
    private val KINDS =
        mapOf(
            "bar" to Chart.Kind.COLUMNS,
            "line" to Chart.Kind.LINES,
            "scatter" to Chart.Kind.LINES,
            "area" to Chart.Kind.AREAS,
            "circle" to Chart.Kind.PIE,
            "ring" to Chart.Kind.RING,
        )

    /** As LibreOffice gives them, when nobody chose one. */
    private val COLORS =
        listOf(0xFF004586, 0xFFFF420E, 0xFFFFD320, 0xFF579D1C, 0xFF7E0021, 0xFF83CAFF, 0xFF314004, 0xFFAECF00)
            .map { it.toInt() }

    /** Null: it is of a kind that nobody here can draw. */
    fun read(tree: Tag): Chart? {
        val chart = tree.at("body", "chart", "chart") ?: return null
        val kind = KINDS[chart["class"]?.substringAfter(':')] ?: return null
        val table = chart.at("table") ?: return null
        val styles = OdfStyles(tree, null)
        val plot = chart.at("plot-area")
        val fact = { name: String -> styles.fact("chart", plot?.get("style-name"), "chart", name) == "true" }
        val sets = plot?.all("series").orEmpty()
        val lines =
            table
                .all("table-rows")
                .flatMap { it.all("table-row") }
                .take(MOST)
                .map { it.all("table-cell") }
        val names =
            table
                .at("table-header-rows", "table-row")
                ?.all("table-cell")
                .orEmpty()
                .map { it.words }
        val isPie = kind == Chart.Kind.PIE || kind == Chart.Kind.RING
        val rows =
            sets.mapIndexed { at, set ->
                val points =
                    set.all("data-point").flatMap { point ->
                        List((point.whole("repeated") ?: 1).coerceIn(1, MOST)) { point }
                    }
                Chart.Row(
                    names.getOrElse(at + 1) { "" },
                    styles.color(set) ?: COLORS[at % COLORS.size],
                    lines.map {
                        it
                            .getOrNull(at + 1)
                            ?.get("value")
                            ?.toFloatOrNull()
                            ?.takeIf(Float::isFinite)
                    },
                    if (isPie) {
                        lines.indices.map {
                            styles.color(
                                points.getOrNull(it),
                            ) ?: COLORS[it % COLORS.size]
                        }
                    } else {
                        emptyList()
                    },
                )
            }
        if (rows.all { it.values.isEmpty() }) return null
        return Chart(
            if (kind == Chart.Kind.COLUMNS && fact("vertical")) Chart.Kind.BARS else kind,
            chart.at("title")?.words.orEmpty(),
            lines.map { it.firstOrNull()?.words.orEmpty() },
            rows,
            fact("stacked") || fact("percentage"),
        )
    }

    private fun OdfStyles.color(tag: Tag?): Int? =
        tag?.get("style-name")?.let {
            colorOf(fact("chart", it, "graphic", "fill-color"))
        }
}
