package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** From which side a page comes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ArriveTest {
    @get:Rule val compose = createComposeRule()
    private var steps by mutableStateOf(listOf("home")) // why: the person goes on

    private var isReady by mutableStateOf(true) // why: a list is read

    private fun begin(direction: LayoutDirection = LayoutDirection.Ltr) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Stage(steps.last(), steps.size, isReady = isReady) {
                    Box(Modifier.fillMaxSize().arrives()) { Box(Modifier.size(9.dp).testTag("page")) }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
    }

    /** Where the page is a moment after each step, and at the end. */
    private fun go(
        vararg next: String,
        moments: Int = 4,
    ): Pair<Float, Float> {
        compose.runOnUiThread {
            steps = next.asList()
            Snapshot.sendApplyNotifications()
        }
        repeat(moments) { compose.mainClock.advanceTimeByFrame() }
        val early = left()
        compose.mainClock.advanceTimeBy(2_000)
        return early - rest to left() - rest
    }

    private var rest = 0f // why: from the right it is measured from another edge

    private fun left() =
        compose
            .onNodeWithTag("page")
            .fetchSemanticsNode()
            .boundsInRoot.left

    @Test
    fun `the first page is there at once, a deeper one comes from the end, and Back from the start`() {
        begin()
        assertEquals(0f, left(), 0f)
        val (deeper, there) = go("home", "settings")
        assertTrue("it began at $deeper", deeper > 5f)
        assertEquals(0f, there, 0.5f)
        val (back, home) = go("home")
        assertTrue("it began at $back", back < 0f)
        assertEquals(0f, home, 0.5f)
    }

    @Test
    fun `a page without its lines waits for them, but not for ever`() {
        begin()
        isReady = false
        val waits = go("home", "folder", moments = 12).first
        assertEquals("it stands where it begins", 20f, waits, 0.1f)
        assertEquals("a slow one comes without them", 0f, left(), 0.5f)
    }

    @Test
    fun `in Hebrew both sides are turned around`() {
        begin(LayoutDirection.Rtl)
        rest = left()
        val (deeper, there) = go("home", "settings")
        assertTrue("it began at $deeper", deeper < 0f)
        assertEquals(0f, there, 0.5f)
    }

    @Test
    fun `a page inside of another one comes only with its own step`() {
        begin()
        go("home", "settings")
        assertTrue(go("home", "settings", "about").first > 5f)
        assertTrue(go("home", "settings").first < 0f)
    }
}
