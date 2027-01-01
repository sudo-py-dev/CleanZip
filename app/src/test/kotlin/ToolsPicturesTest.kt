package com.cleanfolder.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import com.cleanfolder.app.Scene.actions
import com.cleanfolder.app.Scene.download
import com.cleanfolder.app.Scene.opened
import com.cleanfolder.app.Scene.state
import com.cleanfolder.app.Scene.trip
import com.cleanfolder.app.Scene.way
import com.cleanfolder.app.compress.CompressScreen
import com.cleanfolder.app.compress.stuffOf
import com.cleanfolder.app.desk.Adding
import com.cleanfolder.app.desk.Course
import com.cleanfolder.app.desk.Fresh
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.JobKind
import com.cleanfolder.app.desk.Measured
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Work
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Facts
import com.cleanfolder.app.engine.Manner
import com.cleanfolder.app.engine.Speed
import com.cleanfolder.app.extract.ExtractActions
import com.cleanfolder.app.extract.ExtractScreen
import com.cleanfolder.app.extract.Goal
import com.cleanfolder.app.extract.Load
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.folders.MoreActions
import com.cleanfolder.app.folders.MoreLines
import com.cleanfolder.app.folders.Usable
import com.cleanfolder.app.inside.InsideScreen
import com.cleanfolder.app.tools.BenchmarkScreen
import com.cleanfolder.app.tools.FactsSheet
import com.cleanfolder.app.tools.RenameDialog
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import com.cleanfolder.app.ui.together
import org.junit.Test

/** The three dots, and all that comes from them. */
class ToolsPicturesTest(
    look: Look,
) : Pictures(look) {
    @Composable
    private fun Behind() = InsideScreen(Scene.inside.start, state.copy(opened = opened), actions) {}

    /** Only its lines. A menu has a window of its own, and that cannot be drawn here. */
    private fun menu(
        name: String,
        usable: Usable,
    ) = draw(name) {
        Surface(Modifier.safeDrawingPadding(), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.width(IntrinsicSize.Max).verticalScroll(rememberScrollState())) {
                MoreLines(usable, MoreActions(), {})
            }
        }
    }

    @Test fun more() = menu("more", Usable(canMakeFolder = true, isFavorite = false, canRefresh = true))

    @Test fun moreZip() = menu("more-zip", Usable(true, true, true, true))

    @Test fun info() =
        draw("info") {
            Behind()
            val note = "Photos from the week at the sea. Please keep them."
            val facts = Facts("RAR 5", 12, 2, 402_000_000, 310_000_000, true, true, listOf("m3"), note)
            FactsSheet("Trip.rar", facts) {}
        }

    @Test fun rename() =
        draw("rename") {
            Behind()
            RenameDialog(trip, {}, {})
        }

    @Test fun longNames() =
        draw("long-names") {
            val item = Scene.item(LONG, 1)
            FoldersScreen(way, state.copy(items = listOf(item), fresh = Fresh(listOf(item.file), trip)), actions)
        }

    private fun extract(
        name: String,
        load: Load,
        goal: Goal,
        course: Course = Course(),
        isSaved: Boolean = true,
    ) = draw(name) { ExtractScreen(load, goal, course, isSaved, ExtractActions()) }

    @Test fun extract() =
        extract(
            "extract",
            Load("Trip.rar", files = 12, size = 402_000_000),
            Goal(together("/Phone/Download/Trip"), true, 56_000_000_000),
        )

    @Test fun extractMany() =
        extract(
            "extract-many",
            Load("Trip.rar", 3, size = 314_000_000),
            Goal(together("/Phone/Download"), false, 56_000_000_000),
            Course(manner = Manner(Choice.SKIP, true, true)),
            isSaved = false,
        )

    private val rays =
        List(96) { (if (it < 48) 18_400_000 else 212_000_000) * (100 + it * 37 % 41 - 20L) / 100 }
    private val fast = Speed(18_400_000, 212_000_000)

    private fun benchmark(
        name: String,
        measured: Measured,
    ) = draw(name) { BenchmarkScreen(measured, {}, {}, {}) }

    @Test fun benchmark() = benchmark("benchmark", Measured(last = Speed(17_000_000, 206_000_000)))

    @Test fun benchmarkRuns() = benchmark("benchmark-runs", Measured(true, rays.take(61)))

    @Test fun benchmarkDone() =
        benchmark("benchmark-done", Measured(rays = rays, speed = fast, last = Speed(17_000_000, 206_000_000)))

    @Test
    fun benchmarkMoves() {
        var now by mutableStateOf(Measured()) // why: the test goes on to the next moment
        draw("benchmark-moves-0") { BenchmarkScreen(now, {}, {}, {}) }

        fun next(
            name: String,
            measured: Measured,
        ) {
            compose.runOnUiThread {
                now = measured
                Snapshot.sendApplyNotifications()
            }
            moments("benchmark-moves-$name")
        }
        next("1", Measured(isRunning = true))
        next("2", Measured(true, rays.take(30)))
        next("3", Measured(rays = rays, speed = fast, last = Speed(17_000_000, 206_000_000)))
        next("4", Measured(true))
        next("5", Measured())
    }

    @Test fun convert() =
        draw("convert") {
            CompressScreen(stuffOf(trip, checkNotNull(opened.inside).contents, download), {}, {})
        }

    @Test fun adding() =
        draw("adding") {
            val into = Adding(download.resolve("Invoices.zip"), checkNotNull(opened.inside).contents, "", null)
            val picked = setOf(download.resolve("Plan.pdf"), download.resolve("Sunset.jpg"))
            FoldersScreen(way, state.copy(picked = picked, adding = into), actions)
        }

    @Test fun testing() =
        draw("testing") {
            val job = Job(1, JobKind.TEST, trip, Work(402_000_000, 0.42f, 9, 5))
            InsideScreen(Scene.inside.start, state.copy(opened = opened, jobs = listOf(job)), actions) {}
        }

    @Test fun tested() =
        draw("tested") {
            InsideScreen(
                Scene.inside.start,
                state.copy(opened = opened, notice = Notice.Tested("Trip.rar", 12, 0)),
                actions,
            ) {
            }
        }
}

private const val LONG = "80c90346fbc9a377e111b38f608328acdaca8cc8291f7a2c134c9c-2025-10-25-08-49-41-bd86b.zip"
