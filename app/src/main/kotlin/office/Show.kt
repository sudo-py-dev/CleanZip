package com.cleanfolder.app.office

/** The slides of a PowerPoint file. Each one is read when a person comes to it. All sizes are in points. */
class Show(
    val width: Float,
    val height: Float,
    val count: Int,
    /** Of an old file only the words are known. */
    val isBare: Boolean = false,
    private val read: (Int) -> Slide,
) : Office {
    fun slide(at: Int) = read(at)
}

class Slide(
    val back: Fill?,
    /** The first one lies under all others. */
    val things: List<Thing>,
)

/** From its top left. */
data class Place(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/** One thing on a slide. Each thing can have all of these, or only one. */
class Thing(
    val place: Place,
    val look: ThingLook = ThingLook(),
    val writing: Writing? = null,
    val table: Board? = null,
    val chart: Chart? = null,
)

class ThingLook(
    /** As PowerPoint calls it: rect, ellipse and so on. */
    val form: String = "rect",
    /** How round or how long a part of the form is, from 0 to 1. */
    val bend: Float? = null,
    /** Drawn by hand, from 0 to 1 on both sides. */
    val path: List<Stroke> = emptyList(),
    val fill: Fill? = null,
    val rim: Rim? = null,
    val turn: Float = 0f,
    val isMirrored: Boolean = false,
    val isUpsideDown: Boolean = false,
)

/** One step of a pen: M to, L line, C curve, Z close. */
class Stroke(
    val kind: Char,
    val points: List<Float>,
)

class Rim(
    val color: Int,
    val width: Float,
)

sealed interface Fill {
    class Plain(
        val color: Int,
    ) : Fill

    class Fade(
        /** Where each color stands, from 0 to 1. */
        val colors: List<Pair<Float, Int>>,
        val angle: Float,
        /** From here to the edges, from 0 to 1 on both sides. Null: all of it goes in one direction. */
        val middle: Pair<Float, Float>? = null,
    ) : Fill

    class Shot(
        val way: String,
        /** So much is cut off on the left, top, right and bottom, from 0 to 1. */
        val cut: List<Float> = listOf(0f, 0f, 0f, 0f),
        /** Beside each other, as small as they are. */
        val isRepeated: Boolean = false,
    ) : Fill
}

/** The words in a thing. */
class Writing(
    val lines: List<SlideLine>,
    /** Where they stand when there is room: on top, in the middle or at the bottom. */
    val stands: Side = Side.START,
    val space: Space = Space(),
    /** Otherwise one line goes on over the edge. */
    val wraps: Boolean = true,
) {
    class Space(
        val left: Float = 7.2f,
        val top: Float = 3.6f,
        val right: Float = 7.2f,
        val bottom: Float = 3.6f,
    )
}

/** The size in the ink of its bits is in points. */
class SlideLine(
    val bits: List<Bit>,
    val mark: String? = null,
    /** Where the words begin, and where the mark stands beside that. */
    val start: Float = 0f,
    val first: Float = 0f,
    val side: Side = Side.START,
    val isRtl: Boolean? = null,
    val before: Float = 0f,
    val high: Float = 1f,
)

/** A table on a slide. */
class Board(
    val widths: List<Float>,
    val heights: List<Float>,
    val rows: List<List<BoardCell?>>,
)

class BoardCell(
    val writing: Writing,
    val fill: Fill?,
    val columns: Int = 1,
    val rows: Int = 1,
)

class Chart(
    val kind: Kind,
    val title: String,
    val names: List<String>,
    val rows: List<Row>,
    val isStacked: Boolean = false,
) {
    enum class Kind { COLUMNS, BARS, LINES, AREAS, PIE, RING }

    class Row(
        val name: String,
        val color: Int,
        /** Null where there is none. */
        val values: List<Float?>,
        /** Each piece of a pie has its own. */
        val colors: List<Int> = emptyList(),
    )
}
