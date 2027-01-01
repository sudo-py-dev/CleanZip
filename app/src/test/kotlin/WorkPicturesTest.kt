package com.cleanfolder.app

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.cleanfolder.app.Scene.actions
import com.cleanfolder.app.Scene.after
import com.cleanfolder.app.Scene.download
import com.cleanfolder.app.Scene.item
import com.cleanfolder.app.Scene.items
import com.cleanfolder.app.Scene.opened
import com.cleanfolder.app.Scene.state
import com.cleanfolder.app.Scene.trip
import com.cleanfolder.app.Scene.way
import com.cleanfolder.app.compress.CompressScreen
import com.cleanfolder.app.compress.Draft
import com.cleanfolder.app.compress.OTHER
import com.cleanfolder.app.compress.stuffOf
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Ending
import com.cleanfolder.app.desk.Fresh
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.JobKind
import com.cleanfolder.app.desk.Work
import com.cleanfolder.app.engine.Amount
import com.cleanfolder.app.engine.Format
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.inside.InsideScreen
import com.cleanfolder.app.jobs.JobsActions
import com.cleanfolder.app.jobs.JobsScreen
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Test

/** Choosing, compressing and the jobs. */
class WorkPicturesTest(
    look: Look,
) : Pictures(look) {
    private val making = Job(1, JobKind.COMPRESS, download.resolve("Work.7z"), Work(402_000_000, 0.42f, 9, 75))
    private val waiting = Job(2, JobKind.EXTRACT, trip, Work(402_000_000, isWaiting = true))
    private val made = Ending.Done(listOf(download.resolve("Work.7z")), 12, 88_000_000)
    private val jobs =
        listOf(
            making.copy(id = 3, file = download.resolve("Photos of the summer holiday.zip"), ending = made),
            waiting.copy(id = 4, ending = Ending.Failed(Problem.MissingPart("Trip.part3.rar"))),
            waiting.copy(id = 5, ending = Ending.Stopped(3, listOf(download.resolve("Trip")))),
            making,
            waiting,
        )

    @Test fun picking() =
        draw("picking") {
            val picked = setOf(download.resolve("Work"), download.resolve("Sunset.jpg"))
            FoldersScreen(way, state.copy(picked = picked), actions)
        }

    /** The tools come up, the button fills, and what was made is shown. */
    @Test
    fun motion() {
        var now by mutableStateOf(state) // why: the test goes on to the next moment
        draw("foot-0") { FoldersScreen(way, now, actions) }

        fun next(
            name: String,
            state: DeskState,
        ) {
            compose.runOnUiThread {
                now = state
                Snapshot.sendApplyNotifications()
            }
            moments("foot-$name")
        }
        val job = Job(1, JobKind.EXTRACT, trip, Work(402_000_000, 0.55f, 9, 14))
        next("1-choose", state.copy(picked = setOf(download.resolve("Invoices.zip"), trip)))
        next("2-work", state.copy(jobs = listOf(job)))
        next("3-done", after)
    }

    @Test fun work() = draw("work") { FoldersScreen(way, state.copy(jobs = listOf(making, waiting)), actions) }

    @Test fun besides() =
        draw("work-inside") {
            InsideScreen(
                Scene.inside.start,
                state.copy(opened = opened, jobs = listOf(making, waiting)),
                actions,
            ) {}
        }

    @Test fun shared() =
        draw("made") {
            val zip = download.resolve("Work.zip")
            val items = items + item("Work.zip", 9_000_000)
            FoldersScreen(way, state.copy(items = items, fresh = Fresh(listOf(zip), items[1].file, false)), actions)
        }

    @Test fun jobs() = draw("jobs") { JobsScreen(jobs, JobsActions()) }

    @Test fun noJobs() = draw("jobs-empty") { JobsScreen(emptyList(), JobsActions()) }

    private fun compress(
        name: String,
        press: (ComposeContentTestRule) -> Unit = {},
        change: Draft.() -> Unit,
    ) = draw(name, press) {
        val sources = listOf(download.resolve("Work"), download.resolve("Sunset.jpg"))
        val draft = remember { Draft("Download").apply(change) }
        CompressScreen(stuffOf(sources, Amount(13, 402_000_000)), {}, {}, draft)
    }

    @Test fun compress() = compress("compress") { }

    @Test fun compressAll() =
        compress("compress-full", {
            it.onNode(hasScrollAction() and hasAnyDescendant(isToggleable())).performTouchInput { swipeUp() }
        }) {
            format = Format.SEVEN_ZIP
            password.setTextAndPlaceCursorAtEnd("secret")
            part = OTHER
            otherPart = "700"
            deletesSources = true
        }

    @Test fun compressPacked() = compress("compress-packed") { format = Format.TAR_GZ }

    @Test fun compressWrong() = compress("compress-wrong") { password.setTextAndPlaceCursorAtEnd("\u05E1\u05D5\u05D3") }
}
