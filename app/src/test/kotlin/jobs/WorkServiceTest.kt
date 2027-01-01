package com.cleanfolder.app.jobs

import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import com.cleanfolder.app.CleanFolderApp
import com.cleanfolder.app.desk.Ending
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.JobKind
import com.cleanfolder.app.desk.Work
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Watcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Leaving the app while it works. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkServiceTest {
    private val app = RuntimeEnvironment.getApplication() as CleanFolderApp
    private val jobs = app.desk.jobs
    private val notes = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val like = Job(0, JobKind.COMPRESS, File("Trip.zip"), Work(1_000))
    private val told = CountDownLatch(1)

    private fun main() = shadowOf(Looper.getMainLooper())

    private fun workHalf(watcher: Watcher): Ending {
        watcher.onProgress(0.5f, 0)
        told.countDown()
        while (!watcher.isStopped) Thread.sleep(5)
        return Ending.Stopped(0, emptyList())
    }

    private fun Notification?.text(key: String) = this?.extras?.getCharSequence(key)?.toString()

    private fun until(test: () -> Boolean) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!test() && System.nanoTime() < end) {
            Thread.sleep(10)
            main().idleFor(600, TimeUnit.MILLISECONDS)
        }
        assertTrue(test())
    }

    @Test
    fun `work goes on with an even bar and Stop in the notification`() {
        jobs.add(like, ::workHalf, {})
        main().idle()
        assertEquals(WorkService::class.java.name, shadowOf(app).nextStartedService.component?.className)
        assertTrue(told.await(10, TimeUnit.SECONDS))
        val service = Robolectric.buildService(WorkService::class.java).create().startCommand(0, 1)
        until { notes.getNotification(WorkNotes.WORK)?.extras?.getInt(Notification.EXTRA_PROGRESS) == 500 }
        val note = notes.getNotification(WorkNotes.WORK)
        assertEquals(1_000, note.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertEquals("Making an archive", note.text(Notification.EXTRA_TITLE))
        assertEquals(
            "Stop",
            note.actions
                .single()
                .title
                .toString(),
        )
        assertNotNull(ShadowPowerManager.getLatestWakeLock())

        service.get().onStartCommand(Intent(WorkService.STOP), 0, 2)
        until { shadowOf(service.get()).isStoppedBySelf }
        assertTrue(
            jobs.all.value
                .single()
                .ending is Ending.Stopped,
        )
        service.destroy()
    }

    @Test
    fun `without work it ends at once`() {
        val service = Robolectric.buildService(WorkService::class.java).create().startCommand(0, 1)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun `it says what is ready, what failed, and what asks, but not what the person stopped`() {
        val work = WorkNotes(app)

        fun last() =
            notes.allNotifications
                .lastOrNull()
                .text(Notification.EXTRA_TITLE)
                ?.filterNot { it.category == CharCategory.FORMAT }
        work.showEnd(like.copy(ending = Ending.Stopped(0, emptyList())))
        assertNull(last())
        work.showQuestion(like)
        assertEquals("Trip.zip waits for your answer", last())
        work.showQuestion(null)
        assertNull(last())
        work.showEnd(like.copy(ending = Ending.Done(emptyList(), 1, 1)))
        assertEquals("Trip.zip is ready", last())
        work.showEnd(like.copy(ending = Ending.Failed(Problem.CannotWrite())))
        assertEquals("Trip.zip was not finished", last())
    }
}
