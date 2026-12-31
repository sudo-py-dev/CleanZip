package com.cleanzip.app

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.after
import com.cleanzip.app.Scene.items
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.way
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.desk.Coming
import com.cleanzip.app.desk.Found
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MoreActions
import com.cleanzip.app.folders.MoreSheet
import com.cleanzip.app.folders.SearchActions
import com.cleanzip.app.folders.SearchScreen
import com.cleanzip.app.folders.Way
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** Every screen with made-up files. */
class PicturesTest(
    look: Look,
) : Pictures(look) {
    @Test fun access() = draw("access") { AccessScreen(hasNoPage = false, {}) {} }

    @Test fun accessFailed() =
        draw("access-failed") { AccessScreen(hasNoPage = false, {}, Notice.Failed(Problem.Unreadable())) {} }

    @Test fun coming() = draw("coming") { ComingScreen(Coming("Trip to the sea.rar", 0.4f)) {} }

    @Test fun guest() =
        draw("guest") {
            val way = Way(stringResource(R.string.from_other_app), stringResource(R.string.goes_to_download))
            val only = Scene.items.filter { it.file == Scene.trip }
            FoldersScreen(way, Scene.state.copy(items = only, opened = Scene.opened), Scene.actions)
        }

    @Test fun folders() = draw("folders") { FoldersScreen(way, state, actions) }

    @Test fun empty() = draw("empty") { FoldersScreen(way, state.copy(items = emptyList()), actions) }

    @Test fun fresh() = draw("fresh") { FoldersScreen(way, after, actions) }

    @Test fun failed() =
        draw("failed") {
            val problem = Problem.MissingPart("Trip.part3.rar")
            FoldersScreen(way, state.copy(notice = Notice.Failed(problem)), actions)
        }

    private fun search(
        name: String,
        found: Found,
    ) = draw(name) { SearchScreen(found, "Download", null, SearchActions()) }

    @Test fun search() = search("search", Found(Scene.download, text = "o", items = Scene.items, hasMore = false))

    @Test fun searchEmpty() = search("search-empty", Found(Scene.download))

    @Test fun searchNothing() = search("search-nothing", Found(Scene.download, text = "xyz"))

    @Test fun more() =
        draw("more") {
            FoldersScreen(Scene.way, Scene.state, Scene.actions)
            MoreSheet(MoreActions()) {}
        }

    @Test fun insideSearch() =
        draw("inside-search", {
            it.onNode(hasContentDescription("Search") or hasContentDescription("חיפוש")).performClick()
            it.mainClock.advanceTimeBy(500)
            it.onNode(hasSetTextAction()).performTextInput("a")
        }) {
            InsideScreen(Scene.inside.root, Scene.opened, Scene.actions) {}
        }
}
