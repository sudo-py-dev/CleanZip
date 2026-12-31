package com.cleanzip.app.live

import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.desk.Work
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class LiveTest {
    private val live = Live()
    private val file = File("/a.zip")
    private val job = Job(7, JobKind.EXTRACT, file, Work(1))
    private val done = job.copy(ending = Ending.Done(emptyList(), 1, 1))

    private fun stage(state: DeskState) = live.stageOf(state)

    @Test
    fun `the bar opens for what is ticked, in a folder or in an archive`() {
        assertEquals(Stage.SHUT, stage(DeskState()))
        assertEquals(Stage.SHUT, stage(DeskState(picked = emptySet())))
        assertEquals(Stage.CHOOSING, stage(DeskState(picked = setOf(file))))
        assertEquals(Stage.CHOOSING, stage(DeskState(opened = Opened(file, chosen = setOf(1)))))
        assertEquals(
            Stage.WORKING,
            stage(DeskState(opened = Opened(file, chosen = setOf(1), work = Work(1)), jobs = listOf(job))),
        )
    }

    @Test
    fun `the ring shows the work, then its end, and then the bar closes`() {
        assertEquals(Stage.WORKING, stage(DeskState(jobs = listOf(job))))
        live.show(job.id)
        assertEquals(Stage.DONE, stage(DeskState(jobs = listOf(done))))
        live.hide(job.id)
        assertEquals(Stage.SHUT, stage(DeskState(jobs = listOf(done))))
    }

    @Test
    fun `a ring that was put away stays away, and the next job has its own`() {
        live.show(job.id)
        live.hide(job.id)
        assertEquals(Stage.SHUT, stage(DeskState(jobs = listOf(job))))
        assertEquals(Stage.WORKING, stage(DeskState(jobs = listOf(done, job.copy(id = 8)))))
    }

    @Test
    fun `work that was stopped has no check mark`() {
        live.show(job.id)
        assertEquals(Stage.SHUT, stage(DeskState(jobs = listOf(job.copy(ending = Ending.Stopped(0, emptyList()))))))
    }
}
