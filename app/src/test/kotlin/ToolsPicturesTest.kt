package com.cleanzip.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.download
import com.cleanzip.app.Scene.opened
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.trip
import com.cleanzip.app.Scene.way
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.desk.Adding
import com.cleanzip.app.desk.Course
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Work
import com.cleanzip.app.engine.Choice
import com.cleanzip.app.engine.Facts
import com.cleanzip.app.engine.Manner
import com.cleanzip.app.engine.Speed
import com.cleanzip.app.extract.ExtractActions
import com.cleanzip.app.extract.ExtractScreen
import com.cleanzip.app.extract.Goal
import com.cleanzip.app.extract.Load
import com.cleanzip.app.files.Space
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MoreActions
import com.cleanzip.app.folders.MoreLines
import com.cleanzip.app.folders.Side
import com.cleanzip.app.folders.SideActions
import com.cleanzip.app.folders.Storage
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.folders.Way
import com.cleanzip.app.folders.WithSide
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.tools.BenchmarkScreen
import com.cleanzip.app.tools.FactsSheet
import com.cleanzip.app.tools.RenameDialog
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import com.cleanzip.app.ui.together
import org.junit.Test

/** The three dots, and all that comes from them. */
class ToolsPicturesTest(
    look: Look,
) : Pictures(look) {
    @Composable
    private fun Behind() = InsideScreen(Scene.inside.start, state.copy(opened = opened), way, actions) {}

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

    @Test fun more() = menu("more", Usable())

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

    private fun side(
        name: String,
        vararg folders: String,
    ) = draw(name) {
        val space = Space(422_000_000_000, 478_000_000_000)
        val places = folders.map { download.resolve(it) to Way(it, "", above = way.path) }
        val storages =
            listOf(
                Storage(download, stringResource(R.string.phone), false, space),
                Storage(download, stringResource(R.string.memory_card), true, Space(9_000_000_000, 64_000_000_000)),
            )
        val side = Side(storages, "3 items \u00B7 1.2 GB", "56 GB free", places.take(2), way, places)
        WithSide(rememberDrawerState(DrawerValue.Open), side, SideActions()) { FoldersScreen(way, state, actions) }
    }

    @Test fun side() = side("side", "Work", LONG, "Trip.rar")

    @Test fun longNames() =
        draw("long-names") {
            val item = Scene.item(LONG, 1)
            FoldersScreen(way, state.copy(items = listOf(item), fresh = Fresh(listOf(item.file), trip)), actions)
        }

    @Test fun sideEmpty() = side("side-empty")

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
            InsideScreen(Scene.inside.start, state.copy(opened = opened, jobs = listOf(job)), way, actions) {}
        }

    @Test fun tested() =
        draw("tested") {
            InsideScreen(
                Scene.inside.start,
                state.copy(opened = opened, notice = Notice.Tested("Trip.rar", 12, 0)),
                way,
                actions,
            ) {
            }
        }
}

private const val LONG = "80c90346fbc9a377e111b38f608328acdaca8cc8291f7a2c134c9c-2025-10-25-08-49-41-bd86b.zip"
