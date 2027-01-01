package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Space

/** One page of the PDF. It is there at once as an empty paper, then as a whole, then sharp where the person looks. */
@Composable
internal fun Leaf(
    leaves: Leaves,
    page: Int,
    near: Nearness,
    /** Of the screen, in pixels. */
    width: Float,
    ink: LeafInk,
    hits: List<Hit>,
    hitNow: Hit?,
    chosen: Chosen?,
    touch: LeafTouch,
) {
    val density = LocalDensity.current
    val edge = with(density) { Space.s.toPx() }
    val size by produceState(leaves.sizeNow(page) ?: leaves.sizeNow(0) ?: A4, page) {
        leaves.size(page)?.let { value = it }
    }
    // A page that is broken has a word on it
    val whole by produceState<Look>(Look.Coming, page, width) {
        value = leaves.whole(page, (width - 2 * edge).toInt())?.let(Look::There) ?: Look.Broken
    }
    val links by produceState(emptyList(), page, whole is Look.There) {
        if (whole is Look.There) value = leaves.links(page)
    }
    val fit = (width - 2 * edge) / size.width
    val shape = remember(page, near) { LeafShape(near) }
    shape.fit = fit
    shape.edge = edge
    val sharp by rememberSharp(leaves, page, shape, size, (whole as? Look.There)?.picture)
    val places = rememberUpdatedState(LeafMarks(links, chosen, touch))
    val name = stringResource(R.string.page_of, page + 1, leaves.count)
    val height = with(density) { (near.scale * (size.height * fit + edge)).toDp() }
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .semantics { contentDescription = name }
            .pointerInput(page) { taps(page, shape) { places.value } }
            .pointerInput(page) { chooses(page, shape) { places.value } }
            .pointerInput(page, chosen != null) { if (chosen != null) pulls(page, shape) { places.value } }
            .drawBehind {
                val scale = shape.scale
                val from = shape.from
                val paper = Rect(from, size * scale)
                drawRect(ink.paper, paper.topLeft, paper.size)
                (whole as? Look.There)?.let { place(it.picture, paper, ink) }
                sharp?.let { place(it.picture, (it.part * scale).translate(from), ink) }
                hits.forEach { mark(it.areas, from, scale, if (it === hitNow) ink.foundNow else ink.found) }
                if (chosen != null) {
                    mark(chosen.areas, from, scale, ink.chosen)
                    handle(from + chosen.from.at * scale, ink.handle)
                    handle(from + chosen.to.at * scale, ink.handle)
                }
            },
        Alignment.Center,
    ) {
        if (whole is Look.Broken) {
            Text(stringResource(R.string.page_broken), color = MaterialTheme.colorScheme.error)
        }
    }
}

private sealed interface Look {
    data object Coming : Look

    data object Broken : Look

    class There(
        val picture: Bitmap,
    ) : Look
}

private val A4 = Size(595f, 842f)
