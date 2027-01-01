package com.cleanfolder.app.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchmarkTest {
    private val sample = Benchmark.sample(300_000)

    private class Looker(
        private val most: Int = Int.MAX_VALUE,
    ) : Eyes {
        val rays = ArrayList<Long>()
        override val isStopped get() = rays.size >= most

        override fun onRay(speed: Long) {
            rays += speed
        }
    }

    private fun benchmark(): Benchmark {
        var time = 0L // why: a clock for the test, each look is a moment later
        return Benchmark({ time.also { time += 10_000_000 } }, 2, sample)
    }

    @Test
    fun `it measures both ways, and each of the moments is told`() {
        val eyes = Looker()
        val speed = checkNotNull(benchmark().run(eyes))
        assertTrue(speed.compress > 0 && speed.extract > 0)
        assertEquals(Benchmark.RAYS, eyes.rays.size)
        assertTrue(eyes.rays.all { it > 0 })
    }

    @Test
    fun `Stop ends it at once, and the sample is always the same`() {
        assertNull(benchmark().run(Looker(0)))
        val eyes = Looker(5)
        assertNull(benchmark().run(eyes))
        assertTrue(eyes.rays.size in 5..Benchmark.RAYS / 2)
        assertArrayEquals(sample, Benchmark.sample(300_000))
    }

    @Test
    fun `twice as fast is twice as many points`() {
        assertEquals(1249, Speed(18_400_000, 212_000_000).points)
        assertEquals(2498, Speed(36_800_000, 424_000_000).points)
    }
}
