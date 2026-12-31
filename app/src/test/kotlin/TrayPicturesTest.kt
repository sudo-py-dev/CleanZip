package com.cleanzip.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.download
import com.cleanzip.app.Scene.item
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.way
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Tray
import com.cleanzip.app.desk.Work
import com.cleanzip.app.engine.Arrived
import com.cleanzip.app.engine.Step
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.tools.FolderDialog
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** Files that come along in the tray, from the tick to their new place. */
class TrayPicturesTest(
    look: Look,
) : Pictures(look) {
    private val work = download.resolve("Work")
    private val files = listOf("Beach.mp4", "Sunset.jpg").map(download::resolve)
    private val inWork = state.copy(folder = work, items = listOf(item("Letters", 4), item("Contract.pdf", 900_000)))
    private val tray = Tray(files, isMove = true, weight = 1_206_000_000)
    private val job = Job(7, JobKind.MOVE, work.resolve("Beach.mp4"), Work(1_206_000_000, 0.55f, 1, 14))
    private val made = files.map { work.resolve(it.name) }
    private val arrived = Arrived(made, files.zip(made, ::Step), 2, 1_206_000_000, emptyList(), false)
    private val done = job.copy(ending = Ending.Done(made, 2, 1_206_000_000, arrived = arrived))
    private val usable = Usable(canMakeFolder = true)

    /** The files fly out of their lines into the tray, and it stays through the folders. */
    @Test
    fun motion() {
        var now by mutableStateOf(state.copy(picked = files.toSet())) // why: the test goes on to the next moment
        draw("tray-0-choose") { FoldersScreen(way, now, actions, usable = usable) }

        fun next(
            name: String,
            state: DeskState,
        ) {
            compose.runOnUiThread {
                now = state
                Snapshot.sendApplyNotifications()
            }
            moments("tray-$name")
        }
        next("1-taken", state.copy(tray = tray))
        next("2-there", inWork.copy(tray = tray))
        next("3-moving", inWork.copy(tray = tray.copy(job = 7), jobs = listOf(job)))
        val items = inWork.items.orEmpty() + item("Beach.mp4", 1_200_000_000) + item("Sunset.jpg", 6_000_000)
        val fresh = Fresh(items.takeLast(2).map { it.file }, items.last().file, false)
        next("4-done", inWork.copy(items = items, tray = tray.copy(job = 7), jobs = listOf(done), fresh = fresh))
    }

    @Test fun copied() =
        draw("tray-copied") {
            val copied = done.copy(kind = JobKind.COPY)
            FoldersScreen(way, inWork.copy(tray = tray.copy(isMove = false, job = 7), jobs = listOf(copied)), actions)
        }

    @Test fun newFolder() = draw("tray-folder") { FolderDialog(download, {}, {}) }
}
