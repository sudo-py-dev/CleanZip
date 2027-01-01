package com.cleanfolder.app.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.toSize

/** How close the person looks at a photo. It is never smaller than the screen, and never leaves it. */
class Zoom {
    private val near = mutableFloatStateOf(1f)
    private val away = mutableStateOf(Offset.Zero)
    val scale get() = near.floatValue
    val offset get() = away.value
    val isClose get() = scale > 1f

    /** [photo] is how big it is on the [screen] without a zoom. False when nothing moved, because it is at its edge. */
    fun move(
        change: Float,
        pan: Offset,
        at: Offset,
        screen: Size,
        photo: Size,
    ): Boolean {
        val new = (scale * change).coerceIn(1f, CLOSEST)
        // What is under the fingers stays there
        val finger = at - screen.center
        val moved = finger - (finger - offset) * (new / scale) + pan
        val x = ((photo.width * new - screen.width) / 2).coerceAtLeast(0f)
        val y = ((photo.height * new - screen.height) / 2).coerceAtLeast(0f)
        val held = Offset(moved.x.coerceIn(-x, x), moved.y.coerceIn(-y, y))
        val isMoved = new != scale || held != offset
        near.floatValue = new
        away.value = held
        return isMoved
    }

    fun rest() {
        near.floatValue = 1f
        away.value = Offset.Zero
    }

    companion object {
        const val CLOSEST = 8f
        const val CLOSER = 3f
    }
}

/** Two fingers or two touches bring the photo closer. One finger is for the next photo, until this one is close. */
internal fun Modifier.zooms(
    zoom: Zoom,
    /** Wide by high. */
    shape: () -> Float,
    onTouch: () -> Unit,
) = pointerInput(zoom) {
    detectTapGestures(
        onDoubleTap = {
            val screen = size.toSize()
            if (zoom.isClose) zoom.rest() else zoom.move(Zoom.CLOSER, Offset.Zero, it, screen, screen.fits(shape()))
        },
        onTap = { onTouch() },
    )
}.pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val fingers = event.changes.count { it.pressed }
            if (fingers > 1 || zoom.isClose) {
                val screen = size.toSize()
                val at = event.calculateCentroid().takeIf { it != Offset.Unspecified } ?: screen.center
                val isMoved =
                    zoom.move(event.calculateZoom(), event.calculatePan(), at, screen, screen.fits(shape()))
                // At its edge the next photo may come
                if (isMoved || fingers > 1) event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}.graphicsLayer {
    scaleX = zoom.scale
    scaleY = zoom.scale
    translationX = zoom.offset.x
    translationY = zoom.offset.y
}

/** The biggest of this [shape] that is seen as a whole. */
internal fun Size.fits(shape: Float) =
    if (width / height > shape) Size(height * shape, height) else Size(width, width / shape)
