package com.cleanfolder.app.write

import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.OverScroller
import kotlin.math.abs

/** The page runs on after the finger, and slows down by itself. The field of Android only follows the finger. */
internal class Throwing(
    private val view: View,
    private val textHeight: () -> Int,
) {
    private val scroller = OverScroller(view.context)
    private val limits = ViewConfiguration.get(view.context)
    private var speed: VelocityTracker? = null // why: only while a finger is down

    fun feel(event: MotionEvent) {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            scroller.forceFinished(true)
            speed?.recycle()
            speed = VelocityTracker.obtain()
        }
        speed?.addMovement(event)
        if (event.actionMasked == MotionEvent.ACTION_UP) throwOn()
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            speed?.recycle()
            speed = null
        }
    }

    private fun throwOn() {
        val tracker = speed ?: return
        tracker.computeCurrentVelocity(SECOND, limits.scaledMaximumFlingVelocity.toFloat())
        val up = tracker.yVelocity
        // To the side it is a selection, or a long line
        if (abs(up) < limits.scaledMinimumFlingVelocity || abs(up) < abs(tracker.xVelocity)) return
        scroller.fling(view.scrollX, view.scrollY, 0, -up.toInt(), view.scrollX, view.scrollX, 0, most())
        view.postInvalidateOnAnimation()
    }

    /** False: nothing runs. */
    fun goOn(): Boolean {
        if (!scroller.computeScrollOffset()) return false
        view.scrollTo(scroller.currX, inside(scroller.currY))
        view.postInvalidateOnAnimation()
        return true
    }

    /** Never above the first line or below the last one. */
    fun inside(place: Int) = place.coerceIn(0, most())

    private fun most() = (textHeight() + view.paddingTop + view.paddingBottom - view.height).coerceAtLeast(0)

    private companion object {
        const val SECOND = 1_000
    }
}
