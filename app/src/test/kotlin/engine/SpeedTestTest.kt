package com.cleanzip.app.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedTestTest {
    private val sample = SpeedTest.sample(300_000)

    @Test
    fun `it measures both ways, evenly to the end`() {
        var time = 0L // why: a clock for the test, each look is a moment later
        val run = Run()
        val speed = checkNotNull(SpeedTest({ time.also { time += 400_000_000 } }, 2, sample).run(run))
        assertTrue(speed.compress > 0 && speed.extract > 0)
        assertTrue(run.parts.zipWithNext().all { (a, b) -> b >= a } && run.parts.last() > 0.9f)
    }

    @Test
    fun `Stop ends it, and the sample is always the same`() {
        assertNull(SpeedTest(cores = 2, sample = sample).run(Run(stopAt = 0f)))
        assertArrayEquals(sample, SpeedTest.sample(300_000))
    }
}
