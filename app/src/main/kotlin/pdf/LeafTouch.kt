package com.cleanfolder.app.pdf

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cleanfolder.app.ui.theme.Space

/** What a finger does on a page. All places are in the points of that page, if nothing else is said. */
internal class LeafTouch(
    val onTap: (link: PdfLink?) -> Unit,
    /** [place] is in pixels, from the top left of its line. */
    val onTwice: (page: Int, place: Offset) -> Unit,
    /** Twice the same edge at first. Then the second one goes with the finger. */
    val onChoose: (page: Int, from: Edge, to: Edge) -> Unit,
)

/** What is on a page now. */
internal class LeafMarks(
    val links: List<PdfLink>,
    val chosen: Chosen?,
    val touch: LeafTouch,
)

internal suspend fun PointerInputScope.taps(
    page: Int,
    shape: LeafShape,
    marks: () -> LeafMarks,
) = detectTapGestures(
    onDoubleTap = { marks().touch.onTwice(page, it) },
    onTap = { marks().touch.onTap(marks().links.at(shape.pointAt(it))) },
)

/** A long press takes a word, and a pull from there takes more. */
internal suspend fun PointerInputScope.chooses(
    page: Int,
    shape: LeafShape,
    marks: () -> LeafMarks,
) {
    var first: Edge? = null // why: it stays where the finger came down
    detectDragGesturesAfterLongPress(onDragStart = {
        first = if (stays(it, shape, marks()) == null) Edge(shape.pointAt(it)) else null
        first?.let { word -> marks().touch.onChoose(page, word, word) }
    }) { change, _ ->
        change.consume()
        first?.let { marks().touch.onChoose(page, it, Edge(shape.pointAt(change.position))) }
    }
}

/** Pulls one of the two handles. */
internal suspend fun PointerInputScope.pulls(
    page: Int,
    shape: LeafShape,
    marks: () -> LeafMarks,
) = awaitEachGesture {
    val down = awaitFirstDown()
    val stays = stays(down.position, shape, marks()) ?: return@awaitEachGesture
    down.consume()
    // The finger is below the word that it means
    val word = down.position - Offset(0f, (RADIUS * 2).dp.toPx())
    drag(down.id) {
        it.consume()
        marks().touch.onChoose(page, stays, Edge(shape.pointAt(word + it.position - down.position)))
    }
}

/** The other end, when the [finger] is on one of the two handles. */
private fun Density.stays(
    finger: Offset,
    shape: LeafShape,
    marks: LeafMarks,
): Edge? {
    val chosen = marks.chosen ?: return null
    val below = Offset(0f, RADIUS.dp.toPx())
    val far = { edge: Edge -> (shape.from + edge.at * shape.scale + below - finger).getDistance() }
    val isFirst = far(chosen.from) < far(chosen.to)
    val (moves, stays) = chosen.run { if (isFirst) from to to else to to from }
    return stays.takeIf { far(moves) < Space.xl.toPx() }
}

/** The link under a finger, or very near to it. */
internal fun List<PdfLink>.at(place: Offset) =
    firstOrNull { link -> link.areas.any { it.inflate(NEAR).contains(place) } }

private const val NEAR = 4f
