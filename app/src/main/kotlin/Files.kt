package com.cleanfolder.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.folders.FoldersActions
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.folders.LocalListing
import com.cleanfolder.app.folders.TrayActions
import com.cleanfolder.app.folders.Way
import com.cleanfolder.app.folders.wayTo
import com.cleanfolder.app.home.text
import com.cleanfolder.app.inside.InsideScreen
import com.cleanfolder.app.inside.Node
import com.cleanfolder.app.inside.Tree
import com.cleanfolder.app.settings.ExtractTo
import com.cleanfolder.app.ui.Stage

/** The folders, and the archive that is open in them. */
@Composable
internal fun Files(
    desk: Desk,
    state: DeskState,
    askForNotes: () -> Unit,
    track: Track,
) {
    val context = LocalContext.current
    val onScreen = track::go
    val app = context.applicationContext as CleanFolderApp
    val opened = state.opened
    // why: Compose keeps it over a turn of the phone. Null is the first page
    var inside by rememberSaveable(opened?.item) { mutableStateOf<String?>(null) }
    var over by rememberSaveable { mutableStateOf<Over?>(null) } // why: the same
    val node = opened?.inside?.let { all -> inside?.let { Tree.find(all.root, it) } ?: all.start }
    // Out of an archive, the list is still where it was
    val list = rememberSaveable(state.folder, state.group, saver = LazyListState.Saver) { LazyListState() }
    // Back leads out of the folder into which the main screen led, and not further up
    val back: () -> Unit = {
        // As it is now, also when Back is pressed faster than the page is drawn
        val now = desk.state.value
        val isQuiet = now.opened == null && now.picked == null && !now.isGathering
        val isEntry = isQuiet && now.folder != null && now.folder.path == track.entry
        if (isEntry || !desk.back()) track.go(Screen.HOME)
        if (now.isHiding && !desk.state.value.isHiding) track.toSafe()
    }
    val actions =
        FoldersActions(
            onItem = {
                if (!desk.tap(it)) app.open(context, it, state.items.orEmpty(), !state.isGuest)
            },
            onChoose = desk.choosing::turn,
            onInside = { inside = it.path },
            onView = { desk.viewing.open(it) },
            // New files come where the person looks
            onAdd = { desk.add(state, node?.path.orEmpty()) { onScreen(Screen.COMPRESS) } },
            onExtract = rememberExtract(desk, state, askForNotes) { onScreen(Screen.EXTRACT) },
            onDelete = { desk.delete(state) },
            onTake = desk::take,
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
            onLeavePicking = {
                if (state.picked != null) desk.changing.leave() else desk.choosing.none()
                if (state.isHiding) track.toSafe()
            },
            onPut = {
                if (state.isHiding) {
                    desk.guarding.put(state.picked.orEmpty().toList())
                    track.toSafe()
                } else {
                    desk.changing.add()
                }
                askForNotes()
            },
            onStopJob = { desk.jobs.stop(it.id) },
            more = moreActions(desk, state, { over = it }, onScreen),
            onBack = back,
        )
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val way = state.group?.let { Way(stringResource(it.text), "") } ?: wayTo(state.folder)
    SideEffect { Place.screen = if (node != null) "inside" else "folders" }
    CompositionLocalProvider(LocalListing provides settings.listing) {
        // A folder inside of an archive is deeper than any folder of the phone
        val depth = stepsOf(state.folder?.path) + if (node == null) 0 else INSIDE + stepsOf(node.path)
        Stage(listOf(state.folder, state.group, node?.path), depth, isReady = node != null || state.items != null) {
            if (node != null) {
                val up: () -> Unit = {
                    val next = above(node.path, start = opened.inside.start)
                    when {
                        next != null -> inside = next
                        state.ticked > 0 -> desk.choosing.none()
                        else -> desk.back()
                    }
                }
                BackHandler(onBack = up)
                InsideScreen(node, state, actions, usable(state), up)
            } else {
                BackHandler(onBack = back)
                FoldersScreen(way, state, actions, usable(state, settings.favorites), list)
            }
        }
    }
    over?.let { now -> ToolsOver(now, desk, state) { over = null } }
}

private fun stepsOf(path: String?) = path.orEmpty().split('/').count { it.isNotEmpty() }

private const val INSIDE = 1_000

/** Null: out of the archive, back to the list. */
internal fun above(
    path: String,
    start: Node,
): String? = if (path == start.path) null else path.substringBeforeLast('/', "")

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
