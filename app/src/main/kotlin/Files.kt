package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.files.pathOf
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MOST_LINES
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.settings.ExtractTo

/** The folders, and the archive that is open in them. */
@Composable
internal fun Files(
    desk: Desk,
    state: DeskState,
    askForNotes: () -> Unit,
    onScreen: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanZipApp
    var inside by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
    var over by rememberSaveable { mutableStateOf<Over?>(null) } // why: the same
    val picker =
        rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
            val place = uri?.let(context::pathOf)
            if (place != null) {
                desk.extract(place)
            } else if (uri != null) {
                desk.say(Notice.WrongPlace)
            }
        }
    val actions =
        FoldersActions(
            onItem = { if (!desk.tap(it) && !context.show(it.file)) desk.say(Notice.NoApp) },
            onChoose = desk::choose,
            onInside = { inside = it.path },
            onExtract = {
                when (app.settings.state.value.extractTo) {
                    ExtractTo.NEW_FOLDER -> desk.extract().also { askForNotes() }
                    ExtractTo.ASK -> picker.launch(null)
                }
            },
            onOtherPlace = { picker.launch(null) },
            onStop = desk::stop,
            onFresh = {
                val fresh = state.fresh
                if (fresh?.isFolder == true) desk.go(fresh.first)
                if (fresh?.isFolder == false && !context.send(fresh.made)) desk.say(Notice.NoApp)
            },
            onPicking = desk.compressing.run { if (state.picked == null) ({ begin() }) else desk.changing::leave },
            onPick = { desk.compressing.run { if (state.picked == null) begin(it.file) else turn(it.file) } },
            onPickAll = desk.compressing::turnAll,
            onCompress = { onScreen(Screen.COMPRESS) },
            onAdd = { desk.changing.add().also { askForNotes() } },
            onJobs = { onScreen(Screen.JOBS) },
            onSearch = { desk.finding.begin(state.folder) },
            onMore = { over = Over.MORE },
            onStopJob = { desk.jobs.stop(it.id) },
            onUp = if (canGoUp(state)) desk::up else null,
        )
    LaunchedEffect(state.opened == null) { if (state.opened == null) inside = null }
    val opened = state.opened
    val node = opened?.inside?.let { all -> inside?.let { Tree.find(all.root, it) } }
    SideEffect { Place.screen = if (node != null) "inside" else "folders" }
    if (node != null) {
        val up = { inside = above(node.path, start = opened.inside.start) }
        BackHandler(onBack = up)
        InsideScreen(node, opened, actions, up)
    } else {
        BackHandler(opened != null || state.picked != null || canGoUp(state)) { desk.back() }
        FoldersScreen(wayTo(state.folder), state, actions)
    }
    // New files come where the person looks: in the open folder, or in the one that the list shows
    val into =
        node?.path ?: opened
            ?.inside
            ?.start
            ?.path
            .orEmpty()
    over?.let { now -> ToolsOver(now, desk, state, into, { over = it }, onScreen) }
}

/** Null: out of the archive, back to the list, which shows the start itself when that is short. */
internal fun above(
    path: String,
    start: Node?,
): String? {
    if (start == null || path == start.path) return null
    val up = path.substringBeforeLast('/', "")
    return up.takeUnless { it == start.path && start.children.size <= MOST_LINES }
}

@Composable
private fun canGoUp(state: DeskState): Boolean {
    val app = LocalContext.current.applicationContext as CleanZipApp
    return remember(state.folder) { app.folders.canGoUp(state.folder) }
}
