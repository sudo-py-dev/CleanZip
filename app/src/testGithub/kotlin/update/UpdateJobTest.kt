package com.cleanfolder.app.update

import android.app.job.JobScheduler
import android.content.Context
import kotlinx.coroutines.MainScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class UpdateJobTest {
    private val app = RuntimeEnvironment.getApplication()
    private val jobs = app.getSystemService(JobScheduler::class.java)

    @Test
    fun `Android wakes the app at the next look, and not when it is turned off`() {
        val saved = app.getSharedPreferences("test", Context.MODE_PRIVATE)
        val nine = TimeUnit.DAYS.toMillis(1_000) + TimeUnit.HOURS.toMillis(9)
        val updates = Updates(saved, "0.0.9", MainScope(), { nine }, { ZoneOffset.UTC }) { null }
        repeat(2) { UpdateJob.schedule(app, updates) }
        assertEquals(TimeUnit.HOURS.toMillis(1), jobs.allPendingJobs.single().minLatencyMillis)
        updates.turn(false)
        UpdateJob.schedule(app, updates)
        assertTrue(jobs.allPendingJobs.isEmpty())
    }
}
