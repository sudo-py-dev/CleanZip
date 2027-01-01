package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Eyes
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Speed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.CountDownLatch

class BenchmarkingTest {
    private val kept =
        object : LastSpeed {
            @Volatile override var speed: Speed? = Speed(1, 2)
        }

    private fun benchmarking(measure: (Eyes) -> Speed?) =
        Benchmarking(CoroutineScope(Dispatchers.Unconfined), Dispatchers.IO, kept, measure)

    private fun Benchmarking.until(test: (Measured) -> Boolean) =
        runBlocking { withTimeout(10_000) { state.first(test) } }

    @Test
    fun `it shows each ray, then the speed beside the last one, and keeps it`() {
        val go = CountDownLatch(1)
        val benchmarking =
            benchmarking {
                it.onRay(7)
                go.await()
                Speed(10, 20)
            }
        benchmarking.start()
        assertNull(benchmarking.until { it.rays == listOf(7L) }.speed)
        go.countDown()
        val end = benchmarking.until { it.speed != null }
        assertEquals(Speed(10, 20) to Speed(1, 2), end.speed to end.last)
        assertFalse(end.isRunning)
        while (kept.speed == end.last) Thread.sleep(5)
        benchmarking.open()
        assertEquals(Measured(last = Speed(10, 20)), benchmarking.state.value)
    }

    @Test
    fun `Stop ends it, keeps nothing, and it can start again`() {
        val benchmarking =
            benchmarking { eyes ->
                while (!eyes.isStopped) Thread.sleep(5)
                null
            }
        benchmarking.start()
        benchmarking.stop()
        assertEquals(Measured(last = Speed(1, 2)), benchmarking.state.value)
        assertEquals(Speed(1, 2), kept.speed)
        benchmarking.start()
        assertEquals(true, benchmarking.state.value.isRunning)
        benchmarking.stop()
    }

    @Test
    fun `when it does not work it says so`() {
        val benchmarking = benchmarking { throw Problem.NotMade() }
        benchmarking.start()
        assertFalse(benchmarking.until { it.hasFailed }.isRunning)
        assertEquals(Speed(1, 2), kept.speed)
    }
}
