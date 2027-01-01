package com.cleanfolder.app.office

/** Reads the numbers of a chart that were saved with it. */
internal class ChartReader(
    private val layers: SlideLayers,
) {
    /** Null: it is of a kind that nobody here can draw. */
    fun read(tree: Tag): Chart? {
        val chart = tree.at("chart") ?: return null
        val plot = chart.at("plotArea")?.inside?.firstOrNull { it.name in KINDS } ?: return null
        val kind = KINDS.getValue(plot.name)
        val isPie = kind == Chart.Kind.PIE || kind == Chart.Kind.RING
        val isLying = plot.at("barDir")?.get("val") == "bar"
        val fills = SlideFills(layers, emptyMap())
        val sets = plot.all("ser")
        val rows =
            sets.mapIndexed { at, set ->
                val values = points(set.at("val") ?: set.at("yVal"))
                val count = (values.keys.maxOrNull() ?: -1) + 1
                val own = (fills.inside(set.at("spPr")) ?: fills.inside(set.at("spPr", "ln"))) as? Fill.Plain
                val pieces =
                    set.all("dPt").associate {
                        it.at("idx")?.whole("val") to
                            (fills.inside(it.at("spPr")) as? Fill.Plain)
                    }
                Chart.Row(
                    set
                        .at("tx")
                        ?.deep()
                        ?.firstOrNull { it.name == "v" }
                        ?.words
                        .orEmpty(),
                    own?.color?.takeIf { it != 0 } ?: accent(at),
                    List(count.coerceAtMost(MOST)) { values[it]?.toFloatOrNull() },
                    if (isPie) List(count.coerceAtMost(MOST)) { pieces[it]?.color ?: accent(it) } else emptyList(),
                )
            }
        if (rows.all { it.values.isEmpty() }) return null
        val names = points(sets.first().at("cat") ?: sets.first().at("xVal"))
        return Chart(
            if (kind == Chart.Kind.COLUMNS && isLying) Chart.Kind.BARS else kind,
            chart
                .at("title")
                ?.deep()
                ?.filter { it.name == "t" }
                ?.joinToString("") { it.words }
                .orEmpty(),
            List(rows.maxOf { it.values.size }) { names[it].orEmpty() },
            rows,
            plot
                .at("grouping")
                ?.get("val")
                .orEmpty()
                .contains("tacked"),
        )
    }

    private fun accent(at: Int) = layers.tones.named("accent${at % 6 + 1}") ?: Tones.BLACK

    private fun points(tag: Tag?): Map<Int, String> =
        tag
            ?.deep()
            .orEmpty()
            .filter { it.name == "pt" }
            .mapNotNull { point -> point.whole("idx")?.let { it to point.at("v")?.words.orEmpty() } }
            .toMap()

    private companion object {
        const val MOST = 2_000
        val KINDS =
            mapOf(
                "barChart" to Chart.Kind.COLUMNS,
                "bar3DChart" to Chart.Kind.COLUMNS,
                "lineChart" to Chart.Kind.LINES,
                "line3DChart" to Chart.Kind.LINES,
                "scatterChart" to Chart.Kind.LINES,
                "areaChart" to Chart.Kind.AREAS,
                "area3DChart" to Chart.Kind.AREAS,
                "pieChart" to Chart.Kind.PIE,
                "pie3DChart" to Chart.Kind.PIE,
                "doughnutChart" to Chart.Kind.RING,
            )
    }
}
