package com.cleanzip.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space

/** A page on its way in. One number leads all that is on it. */
class Arrival(
    /** Deeper in, so it comes from the end. The way back comes from the start. */
    val isDeeper: Boolean,
    /** Between the first screen and another one the menu becomes the arrow, or the arrow the menu. */
    val turnsMenu: Boolean,
) {
    val part = Animatable(0f)
}

internal val LocalArrival = staticCompositionLocalOf<Arrival?> { null }

private class Before<T>(
    // why: only to know from where the next page is reached
    var now: T,
    var depth: Int,
)

/**
 * The cobalt bar stays where it is, and what is below it comes from the side to which the person goes. The old page is
 * gone at once, so it can neither be pressed nor change on its way out.
 */
@Composable
fun <T> Stage(
    now: T,
    /** How many steps it is from the first page. */
    depth: Int,
    /** The one with the menu. */
    home: T? = null,
    content: @Composable () -> Unit,
) {
    val outer = LocalArrival.current
    val before = remember { Before(now, depth) }
    val arrival =
        remember(now) {
            val turns = home != null && (now == home || before.now == home)
            if (before.now == now) null else Arrival(depth >= before.depth, turns)
        }
    SideEffect {
        before.now = now
        before.depth = depth
    }
    LaunchedEffect(arrival) { arrival?.part?.animateTo(1f, Motion.open()) }
    CompositionLocalProvider(LocalArrival provides (arrival ?: outer), content = content)
}

/** Comes in from the side with its page. */
@Composable
internal fun Modifier.arrives(): Modifier {
    val arrival = LocalArrival.current ?: return this
    val isTurned = LocalLayoutDirection.current == LayoutDirection.Rtl
    val side = if (arrival.isDeeper != isTurned) 1 else -1
    return graphicsLayer {
        alpha = arrival.part.value.coerceIn(0f, 1f)
        translationX = side * (1 - arrival.part.value) * Space.way.toPx()
    }
}

/** The buttons at the bottom come up to the thumb. */
@Composable
internal fun Modifier.risesUp(): Modifier {
    val arrival = LocalArrival.current ?: return this
    return graphicsLayer {
        alpha = arrival.part.value.coerceIn(0f, 1f)
        translationY = (1 - arrival.part.value) * Space.xl.toPx()
    }
}

/** Springs to its size when it is new, and again for each new [key]. */
@Composable
fun Modifier.popsIn(
    key: Any? = Unit,
    from: Float = SMALL,
): Modifier {
    val part = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { part.animateTo(1f, Motion.scene()) }
    return graphicsLayer {
        alpha = (part.value * 2).coerceIn(0f, 1f)
        scaleX = from + (1 - from) * part.value
        scaleY = scaleX
    }
}

private const val SMALL = 0.6f
