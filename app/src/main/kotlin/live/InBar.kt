package com.cleanzip.app.live

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size

/** The tools with their words, until the ring has swallowed them. */
@Composable
internal fun Tools(
    tools: List<Tool>,
    live: Live,
    places: BarPlaces,
    stage: Stage,
) {
    // What cannot be seen cannot be pressed either
    val isGone by remember(live) { derivedStateOf { live.ring.value > SWALLOWED } }
    val isOpen by remember(live) { derivedStateOf { live.open.value > HALF } }
    if (isGone) return
    val wide = with(LocalDensity.current) { places.wordWide.toDp() }
    tools.forEachIndexed { n, tool ->
        if (tool.isShy && isOpen) return@forEachIndexed
        if (isOpen) {
            Box(
                Modifier.requiredWidthIn(max = wide).middleAt({ places.word(n) }) {
                    alpha = (places.open * 2 - 1).coerceIn(0f, 1f) * (1 - places.ring * 3).coerceIn(0f, 1f)
                },
            ) { Word(tool.word) }
        }
        if (!tool.isExtra || isOpen) {
            val look =
                Modifier.middleAt({ places.tool(n) }) {
                    if (tool.isExtra) alpha = places.open.coerceIn(0f, 1f)
                    if (tool.isShy) alpha = (1 - places.open * 2).coerceIn(0f, 1f)
                }
            Box(look.graphicsLayer { alpha = (1 - places.ring * 1.3f).coerceIn(0f, 1f) }) {
                RoundTool(tool, stage == Stage.CHOOSING) { live.open.value }
            }
        }
    }
}

/** The ring, with Hide and Stop beside it. */
@Composable
internal fun Work(
    live: Live,
    state: DeskState,
    stage: Stage,
    places: BarPlaces,
    actions: BarActions,
) {
    val job = state.nextJob?.takeIf { it.id != live.hidden } ?: state.jobs.find { it.id == live.shown } ?: return
    val isSeen by remember(live) { derivedStateOf { live.ring.value > 0f } }
    val sides = animateFloatAsState(if (stage == Stage.WORKING) 1f else 0f, Motion.scene(), label = "sides")
    val hasSides by remember { derivedStateOf { sides.value > HALF / 2 } }
    if (!isSeen) return
    val isWorking = stage == Stage.WORKING && !job.work.isWaiting
    val small = Size.tool / Size.ring
    val grow =
        Modifier.middleAt({ places.center }) {
            val now = small + (1 - small) * places.ring
            scaleX = now
            scaleY = now
            alpha = (places.ring * 3).coerceIn(0f, 1f)
        }
    if (isWorking) Box(grow) { Stream(job.kind) }
    if (hasSides) {
        Side(-1, R.drawable.ic_fold, stringResource(R.string.hide), sides::value, places) { live.hide(job.id) }
        Side(1, R.drawable.ic_stop, stringResource(R.string.stop), sides::value, places) { actions.onStop(job) }
    }
    Box(grow) { Ring(job.work, isDone = !job.isOpen) }
}

@Composable
private fun Side(
    which: Int,
    icon: Int,
    word: String,
    out: () -> Float,
    places: BarPlaces,
    onClick: () -> Unit,
) {
    val seen = Modifier.graphicsLayer { alpha = (out() * 2 - 1).coerceIn(0f, 1f) }
    val down = with(LocalDensity.current) { (Size.tool / 2 + Size.mark / 2).toPx() }
    val tool = Tool(word, onClick) { PlainTool(icon) }
    Box(Modifier.middleAt({ places.side(which, out()) }).then(seen)) { RoundTool(tool, isOpen = true) { 1f } }
    val wide = with(LocalDensity.current) { places.wordWide.toDp() }
    Box(Modifier.requiredWidthIn(max = wide).middleAt({ places.side(which, out(), down) }).then(seen)) { Word(word) }
}

/** The icon of a chosen file. On cobalt it has other colors than on its line. */
@Composable
internal fun Flying(
    flight: Flight,
    slot: Float,
    places: BarPlaces,
) {
    LaunchedEffect(slot) {
        if (flight.part.value == 0f) flight.slot.snapTo(slot) else flight.slot.animateTo(slot, Motion.scene())
    }
    val swallowed = { (1 - places.ring * 1.2f).coerceIn(0f, 1f) }
    val move =
        Modifier.middleAt({ places.flight(flight) }) {
            scaleX = swallowed()
            scaleY = swallowed()
            alpha = minOf(1f, flight.part.value * 6).coerceAtLeast(0f)
        }
    Box(move, Alignment.Center) {
        if (flight.face != null) return@Box FaceIcon(flight.kind, flight.face)
        val far = { (flight.part.value * 3 - 1.5f).coerceIn(0f, 1f) }
        Box(Modifier.graphicsLayer { alpha = 1 - far() }) { KindIcon(flight.kind) }
        Box(Modifier.graphicsLayer { alpha = far() }) { KindIcon(flight.kind, isOnCover = true) }
    }
}

private const val SWALLOWED = 0.8f
private const val HALF = 0.5f
