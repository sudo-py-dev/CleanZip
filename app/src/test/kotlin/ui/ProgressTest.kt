package com.cleanfolder.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** Looks at each frame, as an eye does. A picture cannot see a jump. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgressTest {
    @get:Rule val compose = createComposeRule()

    private var step by mutableFloatStateOf(0f) // why: the work goes on
    private val frames = ArrayList<Float>()
    private var shown: State<Float>? = null // why: it is made inside the screen

    /** The clock stands still in this test, so the screen has to be told. */
    private fun goTo(next: Float) =
        compose.runOnUiThread {
            step = next
            Snapshot.sendApplyNotifications()
        }

    private fun watch(glide: @Composable (Float) -> State<Float>) {
        compose.mainClock.autoAdvance = false
        compose.setContent { shown = glide(step) }
        compose.mainClock.advanceTimeByFrame()
        listOf(0.2f, 0.4f, 0.6f, 0.8f, 1f).forEach { next ->
            goTo(next)
            repeat(if (next == 1f) 150 else 30) {
                compose.mainClock.advanceTimeByFrame()
                frames += checkNotNull(shown).value
            }
        }
    }

    @Test
    fun `big steps become an even way that never goes back`() {
        watch { gliding(it) }
        val moves = frames.zipWithNext { a, b -> b - a }
        assertTrue("a jump of ${moves.max()}", moves.max() < 0.02f)
        assertTrue("back by ${moves.min()}", moves.min() > -0.0001f)
        val stops = moves.subList(35, 115).count { abs(it) < 0.0005f }
        assertEquals("frames that stand still between two steps", 0, stops)
        assertEquals("it ends full", 1f, frames.last(), 0.001f)
    }

    @Test
    fun `new work starts at the start, it does not run back`() {
        watch { gliding(it) }
        assertEquals("it was full", 1f, checkNotNull(shown).value, 0.001f)
        goTo(0f)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0f, checkNotNull(shown).value, 0f)
    }
}
