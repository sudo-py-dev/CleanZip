package com.cleanzip.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.after
import com.cleanzip.app.Scene.inside
import com.cleanzip.app.Scene.opened
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.way
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Work
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** The archive that opens in the list. */
class ArchivePicturesTest(
    look: Look,
) : Pictures(look) {
    @Test fun opened() = draw("opened") { FoldersScreen(way, state.copy(opened = opened), actions) }

    @Test fun chosen() =
        draw("chosen") { FoldersScreen(way, state.copy(opened = opened.copy(chosen = setOf(8, 9))), actions) }

    @Test fun working() =
        draw("working") {
            FoldersScreen(way, state.copy(opened = opened.copy(work = Work(402_000_000, 0.55f, 9, 14))), actions)
        }

    @Test fun partly() =
        draw("partly") { FoldersScreen(way, after.copy(notice = Notice.Partly(broken = 2, refused = 1)), actions) }

    @Test fun inside() =
        draw("inside") {
            InsideScreen(inside.start, state.copy(opened = opened.copy(chosen = setOf(1, 9))), way, actions) {}
        }

    /** The archive opens, works, and closes again with its new folder above it. */
    @Test
    fun motion() {
        var now by mutableStateOf(state) // why: the test goes on to the next moment
        draw("motion-0") { FoldersScreen(way, now, actions) }

        fun next(
            name: String,
            state: DeskState,
        ) {
            compose.runOnUiThread {
                now = state
                Snapshot.sendApplyNotifications()
            }
            moments("motion-$name")
        }
        next("1-open", state.copy(opened = opened))
        next("2-work", state.copy(opened = opened.copy(work = Work(402_000_000, 0.6f, 9, 3))))
        next("3-done", after)
    }
}
