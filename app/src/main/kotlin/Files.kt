package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.LocalListing
import com.cleanzip.app.folders.MOST_LINES
import com.cleanzip.app.folders.TrayActions
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.live.Live
import com.cleanzip.app.settings.ExtractTo
import com.cleanzip.app.ui.Stage
import kotlinx.coroutines.launch

/** The folders, and the archive that is open in them. */
@Composable
internal fun Files(
    desk: Desk,
    state: DeskState,
    askForNotes: () -> Unit,
    live: Live,
    onScreen: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    var inside by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
    var over by rememberSaveable { mutableStateOf<Over?>(null) } // why: the same
    val opened = state.opened
    val node = opened?.inside?.let { all -> inside?.let { Tree.find(all.root, it) } }
    LaunchedEffect(opened == null) { if (opened == null) inside = null }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val canGoUp = remember(state.folder) { app.folders.canGoUp(state.folder) }
    val actions =
        FoldersActions(
            onItem = {
                // Who goes on with something else wants to see the list. The work goes on in one line
                state.nextJob?.let { job -> live.hide(job.id) }
                if (!desk.tap(it)) app.open(context, it, state.items.orEmpty(), !state.isGuest)
            },
            onChoose = desk::choose,
            onInside = { inside = it.path },
            onOpenWith = { app.openings.open(context, it.file, asks = true) },
            onView = desk.viewing::open,
            // New files come where the person looks: in the open folder, or in the one that the list shows
            onAdd = {
                desk.add(
                    state,
                    node?.path ?: opened
                        ?.inside
                        ?.start
                        ?.path
                        .orEmpty(),
                ) { onScreen(Screen.COMPRESS) }
            },
            onExtract = rememberExtract(desk, state, askForNotes) { onScreen(Screen.EXTRACT) },
            onDelete = { desk.delete(state) },
            onTake = { isMove ->
                live.takeOff()
                desk.carrying.take(isMove)
            },
            tray =
                TrayActions(
                    { desk.carrying.put().also { askForNotes() } },
                    desk.carrying::undo,
                    desk.carrying::leave,
                ),
            onFresh = {
                val fresh = state.fresh
                if (fresh?.isFolder == true) desk.go(fresh.first)
                if (fresh?.isFolder == false && !context.send(fresh.made)) desk.say(Notice.NoApp)
            },
            onPick = { desk.compressing.run { if (state.picked == null) begin(it.file) else turn(it.file) } },
            onPickAll = desk.compressing::turnAll,
            onLeavePicking = { if (state.picked != null) desk.changing.leave() else desk.chooseNone() },
            onPut = { desk.changing.add().also { askForNotes() } },
            onStopJob = { desk.jobs.stop(it.id) },
            onSide = { scope.launch { drawer.open() } },
            more = moreActions(desk, state, { over = it }, onScreen),
            onUp = if (canGoUp) desk::up else null,
        )
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val way = wayTo(state.folder)
    SideEffect { Place.screen = if (node != null) "inside" else "folders" }
    CompositionLocalProvider(LocalListing provides settings.listing) {
        // A folder inside of an archive is deeper than any folder of the phone
        val depth = stepsOf(state.folder?.path) + if (node == null) 0 else INSIDE + stepsOf(node.path)
        Stage(state.folder to node?.path, depth, isReady = node != null || state.items != null) {
            if (node != null) {
                val up = { inside = above(node.path, start = opened.inside.start) }
                BackHandler(onBack = up)
                InsideScreen(node, state, way, actions, usable(state), live, up)
            } else {
                BackHandler(opened != null || state.picked != null || canGoUp) { desk.back() }
                SidePart(
                    drawer,
                    desk,
                    state,
                    { onScreen(Screen.HELP) },
                    { onScreen(Screen.BIN) },
                    { onScreen(Screen.FILL) },
                ) {
                    FoldersScreen(way, state, actions, usable(state), live)
                }
            }
        }
    }
    over?.let { now -> ToolsOver(now, desk, state) { over = null } }
}

private fun stepsOf(path: String?) = path.orEmpty().split('/').count { it.isNotEmpty() }

private const val INSIDE = 1_000

/** Null: out of the archive, back to the list, which shows the start itself when that is short. */
internal fun above(
    path: String,
    start: Node?,
): String? {
    if (start == null || path == start.path) return null
    val up = path.substringBeforeLast('/', "")
    return up.takeUnless { it == start.path && start.children.size <= MOST_LINES }
}

/** The chosen files become an archive, or files are chosen for the open one. */
private fun Desk.add(
    state: DeskState,
    into: String,
    onCompress: () -> Unit,
) = when {
    !state.picked.isNullOrEmpty() -> onCompress()
    state.opened == null -> say(Notice.TickFirst)
    state.isGuest || state.opened.inside == null -> say(Notice.CannotChange)
    else -> changing.beginAdding(into)
}

private fun Desk.delete(state: DeskState) =
    when {
        !state.picked.isNullOrEmpty() -> picking.delete()
        state.opened?.chosen.isNullOrEmpty() -> say(Notice.TickFirst)
        state.isGuest || state.opened.work != null -> say(Notice.CannotChange)
        else -> changing.delete()
    }

/** The page with the options comes first, unless the person turned it off. */
@Composable
private fun rememberExtract(
    desk: Desk,
    state: DeskState,
    onStarted: () -> Unit,
    onPage: () -> Unit,
): () -> Unit {
    val app = LocalContext.current.applicationContext as CleanFolderApp
    val extracting = { app.settings.state.value.extracting }
    val ask =
        rememberFolderPicker({ desk.say(Notice.WrongPlace) }) {
            desk.extract(extracting().course().copy(place = it))
            onStarted()
        }
    return {
        val opened = state.opened
        when {
            opened?.work != null || (opened != null && opened.inside == null) -> Unit
            opened == null && state.picked.isNullOrEmpty() -> desk.say(Notice.TickFirst)
            extracting().asks -> onPage()
            extracting().to == ExtractTo.ASK -> ask()
            else -> desk.extract(extracting().course()).also { onStarted() }
        }
    }
}
