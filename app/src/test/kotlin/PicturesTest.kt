package com.cleanfolder.app

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.cleanfolder.app.Scene.actions
import com.cleanfolder.app.Scene.after
import com.cleanfolder.app.Scene.items
import com.cleanfolder.app.Scene.state
import com.cleanfolder.app.Scene.way
import com.cleanfolder.app.access.AccessScreen
import com.cleanfolder.app.desk.Coming
import com.cleanfolder.app.desk.Found
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.folders.SearchActions
import com.cleanfolder.app.folders.SearchScreen
import com.cleanfolder.app.folders.Way
import com.cleanfolder.app.inside.InsideScreen
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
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
            val from = stringResource(R.string.from_other_app)
            val way = Way(from, from, from)
            val only = Scene.items.filter { it.file == Scene.trip }
            InsideScreen(
                Scene.inside.start,
                Scene.state.copy(items = only, space = null, guest = Scene.download, opened = Scene.opened),
                Scene.actions,
            ) {
            }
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
    ) = draw(name) { SearchScreen(found, "Download", Scene.items.take(4), null, SearchActions()) }

    @Test fun search() = search("search", Found(Scene.download, text = "o", items = Scene.items, hasMore = false))

    @Test fun searchEmpty() = search("search-empty", Found(Scene.download))

    @Test fun searchNothing() = search("search-nothing", Found(Scene.download, text = "xyz"))

    @Test fun searchPhone() =
        search("search-phone", Found(null, text = "s", group = Group.PICTURES, items = Scene.items.take(3)))

    @Test fun searchRecent() = search("search-recent", Found(null))

    @Test fun insideSearch() =
        draw("inside-search", {
            it.onNode(hasContentDescription("Search") or hasContentDescription("חיפוש")).performClick()
            it.mainClock.advanceTimeBy(500)
            it.onNode(hasSetTextAction()).performTextInput("a")
        }) {
            InsideScreen(Scene.inside.root, state.copy(opened = Scene.opened), actions) {}
        }
}
