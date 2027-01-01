package com.cleanfolder.app.pdf

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The pages, before anything of them is on a screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LeavesTest {
    private val pdf = FakePdf(listOf("Trip to the sea", "bad", "The end"))
    private val leaves = Leaves(pdf, Dispatchers.IO)

    @Test
    fun `a page is drawn once, and again only when it has to be bigger`() =
        runBlocking {
            val first = checkNotNull(leaves.whole(0, 200))
            assertEquals(200, first.width)
            assertSame(first, leaves.whole(0, 150))
            assertEquals(400, leaves.whole(0, 400)?.width)
            assertEquals(2, pdf.drawn)
        }

    @Test
    fun `a broken page is nothing, and the others are there`() =
        runBlocking {
            assertNull(leaves.whole(1, 100))
            assertNotNull(leaves.whole(2, 100))
            Unit
        }

    @Test
    fun `after it is closed nobody gets a page, and nothing falls`() =
        runBlocking {
            leaves.close()
            leaves.close()
            assertTrue(pdf.isClosed)
            assertNull(leaves.whole(0, 100))
            assertEquals(emptyList<Any>(), leaves.find(0, "sea"))
        }

    @Test
    fun `a huge page never takes more memory than there may be`() {
        val poster = Size(10_000f, 10_000f)
        val scale = Leaves.scaleFor(poster, 3f, 1_000_000f)
        assertEquals(1_000_000f, 10_000f * scale * 10_000f * scale, 100f)
        assertEquals(2f, Leaves.scaleFor(Size(100f, 100f), 2f, 1_000_000f))
    }

    @Test
    fun `what is under the fingers stays there`() {
        val near = Nearness(LazyListState(4, 300))
        near.pinch(2f, Offset(500f, 400f), Offset.Zero, 1_000f)
        assertEquals(2f, near.scale)
        assertEquals(-500f, near.side)
        // 700 of the page were above the fingers, and now it is twice as much
        assertEquals(1_000, near.list.firstVisibleItemScrollOffset)
        near.pinch(0.1f, Offset(500f, 400f), Offset.Zero, 1_000f)
        assertEquals(1f, near.scale)
        assertEquals(0f, near.side)
        assertEquals(300, near.list.firstVisibleItemScrollOffset)
    }

    @Test
    fun `it is never closer than it may be, and never leaves the screen`() {
        val near = Nearness(LazyListState())
        near.pinch(100f, Offset(0f, 0f), Offset(900f, 0f), 1_000f)
        assertEquals(Nearness.CLOSEST, near.scale)
        assertEquals(0f, near.side)
        near.pinch(1f, Offset(0f, 0f), Offset(-99_999f, 0f), 1_000f)
        assertEquals(-7_000f, near.side)
        near.turn(Offset.Zero, 1_000f)
        assertEquals(1f, near.scale)
    }
}
