package com.cleanzip.app.office

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable2D
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.toSize
import com.cleanzip.app.R
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.atEdge
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.pinches
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** One cell where the word stands. */
internal data class GridHit(
    val sheet: Int,
    val row: Int,
    val column: Int,
)

/** One sheet: the chosen cell on top, and below it the table, which moves to all sides. */
@Composable
internal fun GridPage(
    sizes: GridSizes,
    ink: PaperInk,
    hits: Set<GridHit>,
    now: GridHit?,
    onCopy: (String) -> Unit,
) = Column(Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val place =
        rememberSaveable(saver = GridPlace.saver(sizes, density.density)) {
            GridPlace(sizes, density.density, density.fontScale.coerceIn(1f, BIGGEST))
        }
    var chosen by rememberSaveable(stateSaver = AREA) { mutableStateOf(sizes.whole(0, 0)) } // why: a finger changes it
    val view = remember(ink) { GridView(place, GridPaint(sizes, ink), ink) }
    LaunchedEffect(now) {
        if (now == null) return@LaunchedEffect
        chosen = sizes.whole(now.row, now.column)
        place.show(now.row, now.column)
    }
    val places = remember(hits) { hits.associateBy { it.row to it.column } }
    val found = { row: Int, column: Int ->
        places[row to column]?.let { if (it == now) ink.foundNow else ink.found }
    }
    CellLine(sizes.grid, chosen, onCopy)
    val name = sizes.grid.name
    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .semantics { contentDescription = name }
            .onSizeChanged { place.screen = it.toSize() }
            .pinches(place) { change, at, pan -> place.pinch(change, at, pan) }
            .scrollable2D(place.drag)
            .pointerInput(place) {
                detectTapGestures { at -> place.cellAt(at)?.let { (row, column) -> chosen = sizes.whole(row, column) } }
            }.pointerInput(place) {
                var first: Area? = null // why: it stays where the finger came down
                val areaAt = { at: Offset -> place.cellAt(at)?.let { (row, column) -> sizes.whole(row, column) } }
                detectDragGesturesAfterLongPress(onDragStart = { at ->
                    first = areaAt(at)?.also { chosen = it }
                }) { change, _ ->
                    change.consume()
                    val (from, to) = (first ?: return@detectDragGesturesAfterLongPress) to areaAt(change.position)
                    if (to != null) chosen = from + to
                }
            },
    ) { drawIntoCanvas { view.draw(it.nativeCanvas, chosen, found) } }
}

/** The name of the cell, all that is in it, and a button that copies it. */
@Composable
private fun CellLine(
    grid: Grid,
    chosen: Area,
    onCopy: (String) -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .lineBelow()
        .padding(horizontal = Space.l),
    Arrangement.spacedBy(Space.m),
    Alignment.CenterVertically,
) {
    val colors = MaterialTheme.colorScheme
    val text = remember(grid, chosen) { grid.text(chosen) }
    Text(chosen.name, color = colors.secondary, style = MaterialTheme.typography.titleSmall)
    Text(
        // Cells that lie below each other are in one line here
        text.take(MOST_SHOWN).replace(SIGNS, "   ").trim(),
        Modifier
            .weight(1f)
            .heightIn(max = Size.cellLine)
            .verticalScroll(rememberScrollState())
            .padding(vertical = Space.s),
        style = MaterialTheme.typography.bodyLarge,
    )
    IconAction(R.drawable.ic_copy, stringResource(R.string.copy), Modifier.atEdge(end = true)) { onCopy(text) }
}

private val AREA =
    listSaver<Area, Int>({ listOf(it.top, it.left, it.bottom, it.right) }) { (a, b, c, d) -> Area(a, b, c, d) }
private val SIGNS = Regex("[\\t\\n]")
private const val MOST_SHOWN = 4_000
private const val BIGGEST = 2f
