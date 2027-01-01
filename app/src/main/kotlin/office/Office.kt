package com.cleanfolder.app.office

/** What is in a file of Word, Excel or PowerPoint, as a person sees it. It is only read. */
sealed interface Office

/** A text with everything that stands in it. */
class Story(
    val parts: List<Part>,
    /** There was more, and it is left out. */
    val isCut: Boolean = false,
    /** Of an old file only the words are known. */
    val isBare: Boolean = false,
) : Office {
    /** The same, but a long table is in pieces, because a screen makes each part at once. */
    val lines: List<Part> by lazy {
        parts.flatMap { part ->
            if (part is Part.Table) {
                part.rows
                    .chunked(
                        PIECE,
                    ).map { Part.Table(it, part.widths, part.isRtl) }
            } else {
                listOf(part)
            }
        }
    }

    private companion object {
        const val PIECE = 6
    }
}

/** The sheets of a table. */
class Book(
    val sheets: List<Grid>,
) : Office

/** What stands below each other in a text. */
sealed interface Part {
    /** One paragraph. */
    class Line(
        val bits: List<Bit>,
        /** 1 is the biggest heading, 0 is none. */
        val level: Int = 0,
        /** What stands before a line of a list. */
        val mark: String? = null,
        val depth: Int = 0,
        val side: Side = Side.START,
        /** Null: its words say it. */
        val isRtl: Boolean? = null,
    ) : Part {
        val text = bits.joinToString("") { it.text }
    }

    class Table(
        val rows: List<List<Cell>>,
        /** How wide each column is beside the others. */
        val widths: List<Float>,
        val isRtl: Boolean = false,
    ) : Part

    class Shot(
        /** Where it lies inside the file. */
        val way: String,
        /** In points. Null: as big as it is. */
        val width: Float? = null,
        val height: Float? = null,
    ) : Part
}

class Cell(
    val parts: List<Part>,
    /** Over so many columns. */
    val span: Int = 1,
    val back: Int? = null,
)

enum class Side { START, CENTER, END, BOTH }

/** Words that look the same. */
data class Bit(
    val text: String,
    val ink: Ink = Ink(),
)

data class Ink(
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderlined: Boolean = false,
    val isStruck: Boolean = false,
    /** Beside the usual letters of the file, which are 1. */
    val size: Float = 1f,
    val color: Int? = null,
    val back: Int? = null,
    /** 1 above the line, -1 below it. */
    val raise: Int = 0,
    val link: String? = null,
)

/** Word cuts a sentence into many runs that look the same. */
internal fun joined(bits: List<Bit>): List<Bit> =
    bits.filter { it.text.isNotEmpty() }.fold(ArrayList()) { all, bit ->
        val last = all.lastOrNull()
        if (last?.ink == bit.ink) all[all.lastIndex] = Bit(last.text + bit.text, bit.ink) else all += bit
        all
    }
