package com.cleanzip.app

import androidx.compose.runtime.Composable
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.download
import com.cleanzip.app.Scene.opened
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.trip
import com.cleanzip.app.Scene.way
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.desk.Adding
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Work
import com.cleanzip.app.engine.Facts
import com.cleanzip.app.engine.Speed
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MoreActions
import com.cleanzip.app.folders.MoreSheet
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.folders.Way
import com.cleanzip.app.tools.FactsSheet
import com.cleanzip.app.tools.FavoritesSheet
import com.cleanzip.app.tools.RenameDialog
import com.cleanzip.app.tools.SpeedScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** The three dots, and all that comes from them. */
class ToolsPicturesTest(
    look: Look,
) : Pictures(look) {
    @Composable
    private fun Behind() = FoldersScreen(way, state.copy(opened = opened), actions)

    @Test fun more() =
        draw("more") {
            FoldersScreen(way, state, actions)
            MoreSheet(MoreActions()) {}
        }

    @Test fun moreRar() =
        draw("more-rar") {
            Behind()
            MoreSheet(MoreActions(), Usable("Trip.rar", 0, false, false, false, true)) {}
        }

    @Test fun moreZip() =
        draw("more-zip") {
            Behind()
            MoreSheet(MoreActions(), Usable("Trip to the sea with everybody.zip", 2, false, true, true, true)) {}
        }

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

    private fun favorites(
        name: String,
        vararg folders: String,
    ) = draw(name) {
        FoldersScreen(way, state, actions)
        val all = folders.map { download.resolve(it) to Way(it, "Phone \u203A Download \u203A $it") }
        FavoritesSheet(all, Way("Download", "Phone \u203A Download"), {}, {}, {}, {})
    }

    @Test fun favorites() = favorites("favorites", "Work", "Photos of the summer holiday")

    @Test fun noFavorites() = favorites("favorites-empty")

    @Test fun speed() = draw("speed") { SpeedScreen(Measured(), {}, {}, {}) }

    @Test fun speedRuns() = draw("speed-runs") { SpeedScreen(Measured(0.4f), {}, {}, {}) }

    @Test fun speedDone() =
        draw(
            "speed-done",
        ) { SpeedScreen(Measured(speed = Speed(18_400_000, 212_000_000)), {}, {}, {}) }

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
            FoldersScreen(way, state.copy(opened = opened, jobs = listOf(job)), actions)
        }

    @Test fun tested() =
        draw("tested") {
            FoldersScreen(way, state.copy(opened = opened, notice = Notice.Tested("Trip.rar", 12, 0)), actions)
        }
}
