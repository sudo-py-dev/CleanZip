package com.cleanfolder.app.office

import java.io.IOException

/** Reads ODT, ODS and ODP, the files of LibreOffice. */
class OdfReader(
    private val parcel: Parcel,
) {
    private val content = parcel.tree("content.xml") ?: throw IOException()
    private val common = parcel.tree("styles.xml")
    private val styles = OdfStyles(content, common)

    fun read(): Office {
        // In a locked file nothing but this list can be read
        val body = content.at("body")?.inside?.firstOrNull { it.name in KINDS } ?: throw IOException()
        return when (body.name) {
            "text" -> text(body)
            "spreadsheet" -> sheets(body)
            else ->
                OdfSlides(
                    body,
                    styles,
                    common,
                ) { way -> parcel.tree("$way/content.xml")?.let(OdfChart::read) }.read()
        }
    }

    private fun text(body: Tag): Story {
        val reader = OdfText(styles)
        val parts = reader.partsOf(body) + reader.notes()
        return Story(parts.take(WordReader.MOST), isCut = parts.size > WordReader.MOST)
    }

    private fun sheets(body: Tag): Book {
        val still = OdfStill(parcel.tree("settings.xml"))
        val grids =
            body
                .all("table")
                .filter { styles.fact("table", it["style-name"], "table", "display") != "false" }
                .map { OdfSheet(it, styles, still).read() }
        if (grids.isEmpty()) throw IOException()
        return Book(grids)
    }

    private companion object {
        val KINDS = setOf("text", "spreadsheet", "presentation")
    }
}

/** What stays still in a sheet is not kept beside it, but in the settings of the file. */
internal class OdfStill(
    settings: Tag?,
) {
    private val views =
        settings
            ?.deep()
            .orEmpty()
            .filter { it.name == "config-item-map-entry" && it["name"] != null }
            .associateBy { it["name"] }

    fun of(
        sheet: String,
        /** Horizontal or Vertical. */
        way: String,
    ): Int {
        val facts = views[sheet]?.all("config-item").orEmpty().associate { it["name"] to it.words }
        val isStill = facts["${way}SplitMode"] == IS_STILL
        return if (isStill) facts["${way}SplitPosition"]?.toIntOrNull() ?: 0 else 0
    }

    private companion object {
        /** 1 is a line that only cuts the window in two. */
        const val IS_STILL = "2"
    }
}
