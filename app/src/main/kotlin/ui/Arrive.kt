package com.cleanzip.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.delay

/** A page on its way in. One number leads all that is on it. */
class Arrival(
    /** Deeper in, so it comes from the end. The way back comes from the start. */
    val isDeeper: Boolean,
    /** Between a screen with the menu and one without it the menu becomes the arrow, or the arrow the menu. */
    val turnsMenu: Boolean,
) {
    val part = Animatable(0f)
}

internal val LocalArrival = staticCompositionLocalOf<Arrival?> { null }

private class Before<T>(
    // why: only to know from where the next page is reached
    var now: T,
    var depth: Int,
    var hasMenu: Boolean?,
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
    /** Otherwise it has an arrow back. Null: the page outside of this one knows. */
    hasMenu: Boolean? = null,
    /** An empty page waits a moment for its lines, so both come as one. */
    isReady: Boolean = true,
    content: @Composable () -> Unit,
) {
    val outer = LocalArrival.current
    val before = remember { Before(now, depth, hasMenu) }
    val arrival =
        remember(now) {
            val turns = hasMenu != before.hasMenu
            if (before.now == now) null else Arrival(depth >= before.depth, turns)
        }
    SideEffect {
        before.now = now
        before.depth = depth
        before.hasMenu = hasMenu
    }
    LaunchedEffect(arrival, isReady) {
        if (!isReady) delay(Motion.PATIENCE_MILLIS)
        arrival?.part?.animateTo(1f, Motion.soft())
    }
    CompositionLocalProvider(LocalArrival provides (arrival ?: outer), content = content)
}

/** Comes in from the side with its page. */
@Composable
internal fun Modifier.arrives(): Modifier {
    val arrival = LocalArrival.current ?: return this
    val isTurned = LocalLayoutDirection.current == LayoutDirection.Rtl
    val side = if (arrival.isDeeper != isTurned) 1 else -1
    return graphicsLayer {
        fades(arrival.part.value)
        translationX = side * (1 - arrival.part.value) * Space.way.toPx()
    }
}

/** The buttons at the bottom come up to the thumb. */
@Composable
internal fun Modifier.risesUp(): Modifier {
    val arrival = LocalArrival.current ?: return this
    return graphicsLayer {
        fades(arrival.part.value)
        translationY = (1 - arrival.part.value) * Space.s.toPx()
    }
}

/** It can be seen early, so the screen is never empty for long. Each part fades by itself, which is light for the phone. */
private fun GraphicsLayerScope.fades(part: Float) {
    alpha = (part * 2).coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/** Grows a little into its place when it is new, and again for each new [key]. */
@Composable
fun Modifier.popsIn(key: Any? = Unit): Modifier {
    val part = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { part.animateTo(1f, Motion.soft()) }
    return graphicsLayer {
        alpha = (part.value * 2).coerceIn(0f, 1f)
        scaleX = SMALL + (1 - SMALL) * part.value
        scaleY = scaleX
    }
}

private const val SMALL = 0.88f
