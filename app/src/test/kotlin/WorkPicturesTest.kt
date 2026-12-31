package com.cleanzip.app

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
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.after
import com.cleanzip.app.Scene.download
import com.cleanzip.app.Scene.item
import com.cleanzip.app.Scene.items
import com.cleanzip.app.Scene.opened
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.trip
import com.cleanzip.app.Scene.way
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.Draft
import com.cleanzip.app.compress.OTHER
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Work
import com.cleanzip.app.engine.Amount
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.jobs.JobsActions
import com.cleanzip.app.jobs.JobsScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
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

    /** Files rise into the bar, the tools become the ring, and the ring goes again. */
    @Test
    fun motion() {
        var now by mutableStateOf(state) // why: the test goes on to the next moment
        draw("bar-0") { FoldersScreen(way, now, actions) }

        fun next(
            name: String,
            state: DeskState,
        ) {
            compose.runOnUiThread {
                now = state
                Snapshot.sendApplyNotifications()
            }
            moments("bar-$name")
        }
        val two = setOf(download.resolve("Invoices.zip"), trip)
        val job = Job(1, JobKind.EXTRACT, trip, Work(402_000_000, 0.55f, 9, 14))
        next("1-choose", state.copy(picked = two))
        next("2-work", state.copy(jobs = listOf(job)))
        next(
            "3-done",
            after.copy(jobs = listOf(job.copy(ending = Ending.Done(listOf(download.resolve("Trip")), 12, 9)))),
        )
        next("4-shut", after)
    }

    @Test fun ring() = draw("ring") { FoldersScreen(way, state.copy(jobs = listOf(making, waiting)), actions) }

    @Test fun besides() =
        draw("strip") {
            InsideScreen(
                Scene.inside.start,
                state.copy(opened = opened, jobs = listOf(making, waiting)),
                way,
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
