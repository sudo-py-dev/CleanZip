package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Found
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.SearchActions
import com.cleanzip.app.folders.SearchScreen
import com.cleanzip.app.folders.wayTo

/** Connects the search with the desk. A folder or an archive that was found is shown in its place. */
@Composable
internal fun SearchPart(
    desk: Desk,
    found: Found,
    notice: Notice?,
) {
    val context = LocalContext.current
    val finding = desk.finding
    SideEffect { Place.screen = "search" }
    BackHandler(onBack = finding::leave)
    val actions =
        SearchActions(finding::type, finding::everywhere, { item ->
            when {
                item.isFolder -> desk.go(item.file).also { finding.leave() }
                item.kind == Kind.ARCHIVE -> desk.show(item.file).also { finding.leave() }
                !context.show(item.file) -> desk.say(Notice.NoApp)
            }
        }, finding::leave)
    SearchScreen(found, wayTo(found.folder).name, notice, actions)
}
