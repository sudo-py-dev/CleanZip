package com.cleanzip.app.desk

import com.cleanzip.app.engine.Problem
import com.cleanzip.app.engine.Progress
import com.cleanzip.app.engine.Speed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch

class SpeedingTest {
    private fun speeding(measure: (Progress) -> Speed?) =
        Speeding(CoroutineScope(Dispatchers.Unconfined), Dispatchers.IO, measure)

    private fun Speeding.until(test: (Measured) -> Boolean) = runBlocking { withTimeout(10_000) { state.first(test) } }

    @Test
    fun `it shows how far it is, and then the speed`() {
        val go = CountDownLatch(1)
        val speeding =
            speeding { progress ->
                progress.onProgress(0.4f, 0)
                go.await()
                Speed(10, 20)
            }
        speeding.start()
        assertNull(speeding.until { it.part == 0.4f }.speed)
        go.countDown()
        assertEquals(20L, speeding.until { it.speed != null }.speed?.extract)
        assertNull(speeding.state.value.part)
    }

    @Test
    fun `Stop ends it and shows nothing, and it can start again`() {
        val speeding =
            speeding { progress ->
                while (!progress.isStopped) Thread.sleep(5)
                null
            }
        speeding.start()
        speeding.stop()
        assertEquals(Measured(), speeding.state.value)
        speeding.start()
        assertEquals(0f, speeding.state.value.part)
        speeding.stop()
    }

    @Test
    fun `when it does not work it says so`() {
        val speeding = speeding { throw Problem.NotMade() }
        speeding.start()
        assertTrue(speeding.until { it.hasFailed }.part == null)
    }
}
