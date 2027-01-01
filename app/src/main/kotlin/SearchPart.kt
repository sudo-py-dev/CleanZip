package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Found
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.LocalListing
import com.cleanzip.app.folders.SearchActions
import com.cleanzip.app.folders.SearchScreen
import com.cleanzip.app.folders.wayTo
import java.io.File

/** Connects the search with the desk. A folder or an archive that was found is shown in its place. */
@Composable
internal fun SearchPart(
    desk: Desk,
    found: Found,
    notice: Notice?,
    /** What was found is shown in its folder. */
    onFolder: (File) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val finding = desk.finding
    SideEffect { Place.screen = "search" }
    BackHandler(onBack = finding::leave)
    val show = { folder: File? ->
        finding.leave()
        if (folder != null) onFolder(folder)
    }
    val actions =
        SearchActions(finding::type, finding::everywhere, { item ->
            when {
                item.isFolder -> desk.go(item.file).also { show(item.file) }
                item.kind == Kind.ARCHIVE -> desk.show(item.file).also { show(item.file.parentFile) }
                else -> app.open(context, item, found.items, canChange = true)
            }
        }, finding::leave)
    val settings by app.settings.state.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalListing provides settings.listing) {
        SearchScreen(found, wayTo(found.folder).name, notice, actions)
    }
}
