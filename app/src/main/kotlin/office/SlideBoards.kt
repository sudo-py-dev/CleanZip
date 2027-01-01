package com.cleanfolder.app.office

import androidx.core.graphics.ColorUtils

/** The tables on slides. */
internal class SlideBoards(
    private val fills: SlideFills,
    private val words: SlideWords,
    private val layers: SlideLayers,
) {
    fun read(
        table: Tag,
        frame: Tag,
        place: Place,
    ): Board {
        val grid =
            table
                .at("tblGrid")
                ?.all("gridCol")
                .orEmpty()
                .map { it.number("w") ?: 1f }
        val scale = place.width / grid.sum().coerceAtLeast(1f)
        val rows = table.all("tr")
        val facts = table.at("tblPr")
        val isOn = { fact: String -> facts?.get(fact) != null && facts.isOn(fact) }
        val hasHead = isOn("firstRow")
        val hasBands = isOn("bandRow")
        return Board(
            grid.map { it * scale },
            rows.map { (it.number("h") ?: 0f) / WordReader.EMU },
            rows.mapIndexed { at, row ->
                val isHead = hasHead && at == 0
                val isBand = hasBands && (at - if (hasHead) 1 else 0) % 2 == 0
                row.all("tc").map { cellOf(it, frame, isHead, isBand, isStyled = facts?.at("tableStyleId") != null) }
            },
        )
    }

    /** Null: another cell lies over it. */
    private fun cellOf(
        cell: Tag,
        frame: Tag,
        isHead: Boolean,
        isBand: Boolean,
        isStyled: Boolean,
    ): BoardCell? {
        if (cell["hMerge"] == "1" || cell["vMerge"] == "1") return null
        val body = cell.at("txBody") ?: return null
        val facts = cell.at("tcPr")
        val color = if (isHead && isStyled) layers.tones.named("lt1") else layers.tones.named("dk1")
        val writing = words.of(body, frame, emptyList(), color, isHead.takeIf { it }) ?: Writing(emptyList())
        val space = { name: String, usual: Float -> facts?.number(name)?.div(WordReader.EMU) ?: usual }
        val stands = facts?.get("anchor")
        return BoardCell(
            Writing(
                writing.lines,
                if (stands == "ctr") {
                    Side.CENTER
                } else if (stands == "b") {
                    Side.END
                } else {
                    Side.START
                },
                Writing.Space(space("marL", 7.2f), space("marT", 3.6f), space("marR", 7.2f), space("marB", 3.6f)),
            ),
            fills.inside(facts) ?: styled(isHead, isBand).takeIf { isStyled },
            cell.whole("gridSpan") ?: 1,
            cell.whole("rowSpan") ?: 1,
        )
    }

    /** As PowerPoint makes a new table, because the style is only a number in the file. */
    private fun styled(
        isHead: Boolean,
        isBand: Boolean,
    ): Fill? {
        val main = layers.tones.named("accent1") ?: return null
        if (isHead) return Fill.Plain(main)
        return Fill.Plain(ColorUtils.blendARGB(Tones.WHITE, main, if (isBand) BAND else PLAIN))
    }

    private companion object {
        const val BAND = 0.25f
        const val PLAIN = 0.12f
    }
}
