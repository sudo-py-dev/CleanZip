package com.cleanzip.app.live

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.files.Kind
import com.cleanzip.app.opening.Face
import com.cleanzip.app.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** What the bar is now: only a bar, or open, with the tools or with the work. */
enum class Stage { SHUT, CHOOSING, WORKING, DONE }

/** The icon of a chosen file, on its way between its line and the bar. */
class Flight(
    val key: String,
    val kind: Kind,
    val from: Offset,
    val face: Face? = null,
) {
    /** 0 on its line, 1 in the bar. */
    val part = Animatable(0f)

    /** Beside the others: 0 is the middle. */
    val slot = Animatable(0f)
}

/** Where the icon of a line is. */
private class Spot {
    // why: only read when a flight begins. As a state each scroll would draw the bar anew
    var where: LayoutCoordinates? = null
    var kind = Kind.OTHER // why: the same
    var face: Face? = null // why: the same
    var isChosen = false // why: the same
}

/** All that moves in the bar. It outlives the page before files come out, so the button goes on where it was. */
class Live {
    /** How far the bar is open. */
    val open = Animatable(0f)

    /** How far the tools are swallowed by the ring. */
    val ring = Animatable(0f)
    val flights = mutableStateListOf<Flight>()

    /** Where the bar is on the screen. */
    var origin = Offset.Zero // why: like the place of a line, it is only read when something is drawn

    /** Where the files lay that come along now. They fly from there into the tray. */
    var starts = emptyMap<String, Offset>()
        private set // why: it is only read when the tray comes

    private val spots = mutableMapOf<String, Spot>()

    /** The job that the person put away, or that was shown to its end. */
    var hidden: Long by mutableLongStateOf(0) // why: Compose keeps it in here
        private set

    /** The job in the ring. */
    var shown: Long by mutableLongStateOf(0) // why: Compose keeps it in here
        private set

    fun show(job: Long) {
        shown = job
    }

    /** It goes on in one line at the bottom. */
    fun hide(job: Long) {
        hidden = job
    }

    fun stageOf(state: DeskState): Stage {
        val job = state.nextJob
        return when {
            state.adding != null -> Stage.SHUT
            state.ticked > 0 -> Stage.CHOOSING
            job != null -> if (job.id == hidden || job.id == state.tray?.job) Stage.SHUT else Stage.WORKING
            shown != hidden && state.jobs.any { it.id == shown && it.ending is Ending.Done } -> Stage.DONE
            else -> Stage.SHUT
        }
    }

    suspend fun moveTo(stage: Stage) {
        val isRing = stage == Stage.WORKING || stage == Stage.DONE
        coroutineScope {
            launch { open.animateTo(if (stage == Stage.SHUT) 0f else 1f, Motion.scene()) }
            launch { ring.animateTo(if (isRing) 1f else 0f, Motion.scene()) }
        }
        if (isRing) flights.clear()
    }

    /** Icons rise from the lines that are chosen now, and go back to those that are not any more. */
    fun follow(
        scope: CoroutineScope,
        isChoosing: Boolean,
    ) {
        flights.filter { !isChoosing || spots[it.key]?.isChosen == false }.forEach { gone ->
            scope.launch {
                gone.part.animateTo(0f, Motion.calm())
                flights -= gone
            }
        }
        if (!isChoosing) return
        val new = spots.filter { (key, spot) -> spot.isChosen && flights.none { it.key == key } }
        new.entries.take((MOST_FLIGHTS - flights.size).coerceAtLeast(0)).forEach { (key, spot) ->
            val where = spot.where?.takeIf { it.isAttached } ?: return@forEach
            flights += Flight(key, spot.kind, where.positionInRoot(), spot.face)
        }
        flights.forEach { scope.launch { if (spots[it.key]?.isChosen != false) it.part.animateTo(1f, Motion.scene()) } }
    }

    /** The chosen ones leave their lines, and not for the bar. */
    fun takeOff() {
        starts =
            spots
                .filter { it.value.isChosen }
                .mapNotNull { (key, spot) -> spot.where?.takeIf { it.isAttached }?.let { key to it.positionInRoot() } }
                .toMap()
        flights.clear()
    }

    @Composable
    internal fun Modifier.spot(
        key: String,
        kind: Kind,
        isChosen: Boolean,
        face: Face?,
    ): Modifier {
        val spot = remember(key) { Spot() }
        SideEffect {
            spot.kind = kind
            spot.face = face
            spot.isChosen = isChosen
            spots[key] = spot
        }
        // The line of a closed and of an open archive are two, with one key
        DisposableEffect(key) { onDispose { if (spots[key] === spot) spots -= key } }
        return onPlaced { spot.where = it }
    }

    private companion object {
        const val MOST_FLIGHTS = 5
    }
}

val LocalLive = compositionLocalOf<Live?> { null }

/** The icon of this line rises into the bar when it is chosen. */
@Composable
internal fun Modifier.rises(
    key: String,
    kind: Kind,
    isChosen: Boolean,
    face: Face? = null,
): Modifier {
    val live = LocalLive.current ?: return this
    return with(live) { spot(key, kind, isChosen, face) }
}
