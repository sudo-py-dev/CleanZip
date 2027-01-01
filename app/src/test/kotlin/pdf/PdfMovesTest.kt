package com.cleanfolder.app.pdf

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.cleanfolder.app.ui.theme.AppTheme
import com.cleanfolder.app.ui.theme.Appearance
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A finger on pages that are closer than the screen is wide. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class PdfMovesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun open(): Nearness {
        val list = LazyListState()
        val near = Nearness(list)
        val leaves = Leaves(FakePdf(List(9) { "Trip to the sea" }), Dispatchers.Unconfined)
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                BoxWithConstraints {
                    val width = constraints.maxWidth.toFloat()
                    val touch = LeafTouch({}, { _, at -> near.turn(at, width) }, { _, _, _ -> })
                    Paper(leaves, near, width, 0.dp) {
                        Leaf(leaves, it, near, width, LeafInk(false), emptyList(), null, null, touch)
                    }
                }
            }
        }
        return near
    }

    private fun pull(
        x: Float,
        y: Float,
    ) {
        compose.onAllNodes(isRoot()).onLast().performTouchInput {
            swipe(center, center + Offset(x, y), 400)
        }
        compose.waitForIdle()
    }

    @Test
    fun `one finger moves a close page to all sides`() {
        val near = open()
        compose.onAllNodes(isRoot()).onLast().performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        assertEquals(2.5f, near.scale)
        val before = near.side
        val high = near.list.firstVisibleItemScrollOffset
        pull(-300f, 0f)
        assertTrue("$before ${near.side}", near.side < before - 200)
        pull(500f, 0f)
        assertTrue("$before ${near.side}", near.side > before)
        pull(0f, -300f)
        assertTrue(
            "$high ${near.list.firstVisibleItemScrollOffset}",
            near.list.firstVisibleItemScrollOffset > high + 200,
        )
        val side = near.side
        val down = near.list.firstVisibleItemScrollOffset
        // A pull across goes both ways at once
        pull(-300f, -300f)
        assertTrue(near.side < side && near.list.firstVisibleItemScrollOffset > down)
    }
}
