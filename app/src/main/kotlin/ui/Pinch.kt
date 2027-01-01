package com.cleanfolder.app.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Two fingers on a page that one finger moves. They come here before the page gets them, or it would take them to
 * scroll. [onPinch] gets how much closer they want it, where they are, and how far they went.
 */
fun Modifier.pinches(
    key: Any,
    onEnd: () -> Unit = {},
    onPinch: (change: Float, at: Offset, pan: Offset) -> Unit,
) = pointerInput(key) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
        var isPinched = false // why: one finger alone ends nothing
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } > 1) {
                val at = event.calculateCentroid()
                if (at != Offset.Unspecified) onPinch(event.calculateZoom(), at, event.calculatePan())
                event.changes.forEach { it.consume() }
                isPinched = true
            }
        } while (event.changes.any { it.pressed })
        if (isPinched) onEnd()
    }
}
