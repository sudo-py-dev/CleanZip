package com.cleanzip.app

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.tryToOpen
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.rememberDraft
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.QuestionActions
import com.cleanzip.app.desk.QuestionDialog
import com.cleanzip.app.engine.Amount
import com.cleanzip.app.engine.sizeOf
import com.cleanzip.app.files.pathOf
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MOST_LINES
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.jobs.JobsActions
import com.cleanzip.app.jobs.JobsScreen
import com.cleanzip.app.settings.ExtractTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private enum class Screen { FOLDERS, COMPRESS, JOBS, SETTINGS }

/** Goes from one screen to the other, and brings each press to the desk. */
@Composable
internal fun Screens(desk: Desk) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanZipApp
    val state by desk.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.FOLDERS) } // why: Compose keeps it over a turn
    val askForNotes = rememberNoteQuestion()
    val jump by app.jump.collectAsStateWithLifecycle()
    LaunchedEffect(jump) {
        when (jump ?: return@LaunchedEffect) {
            Jumps.OPEN -> desk.home().also { screen = Screen.FOLDERS }
            Jumps.COMPRESS -> desk.compressing.begin().also { screen = Screen.FOLDERS }
            Jumps.JOBS -> screen = Screen.JOBS
        }
        app.jump.value = null
    }
    val toFolders = { screen = Screen.FOLDERS }
    val picked = state.picked.orEmpty()
    // After Android closed the app nothing is chosen any more
    LaunchedEffect(picked.isEmpty()) { if (picked.isEmpty() && screen == Screen.COMPRESS) toFolders() }
    when {
        screen == Screen.JOBS -> {
            SideEffect { Place.screen = "jobs" }
            BackHandler(onBack = toFolders)
            val actions =
                JobsActions(
                    onOpen = { desk.showMade(it).also { toFolders() } },
                    onStop = { desk.jobs.stop(it.id) },
                    onClear = desk.jobs::forgetEnded,
                    onBack = toFolders,
                )
            JobsScreen(state.jobs, actions)
        }
        screen == Screen.COMPRESS && picked.isNotEmpty() -> {
            SideEffect { Place.screen = "compress" }
            BackHandler(onBack = toFolders)
            val sources = remember(picked) { picked.toList() }
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val draft = rememberDraft(sources, settings.format)
            CompressScreen(sources, amountOf(sources), toFolders, {
                desk.compressing.start(it)
                toFolders()
                askForNotes()
            }, draft)
        }
        screen == Screen.SETTINGS -> SettingsPart(toFolders)
        else -> {
            Files(desk, state, askForNotes) { screen = it }
            if (state.question ==
                null
            ) {
                UpdateNotice {
                    if (!context.tryToOpen(
                            Intent(Intent.ACTION_VIEW, it.toUri()),
                        )
                    ) {
                        desk.say(Notice.NoApp)
                    }
                }
            }
        }
    }
    state.question?.let {
        QuestionDialog(it, QuestionActions(desk::unlock, desk::extractHuge, desk::stopAsking, desk::leaveQuestion))
    }
}

/** Big folders take a moment to count. */
@Composable
private fun amountOf(sources: List<File>): Amount? {
    val amount by produceState<Amount?>(null, sources) {
        value = withContext(Dispatchers.IO) { sizeOf(sources) }
    }
    return amount
}

@Composable
private fun Files(
    desk: Desk,
    state: DeskState,
    askForNotes: () -> Unit,
    onScreen: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanZipApp
    var inside by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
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
            onPicking = desk.compressing.run { if (state.picked == null) ({ begin() }) else ::leave },
            onPick = { desk.compressing.run { if (state.picked == null) begin(it.file) else turn(it.file) } },
            onPickAll = desk.compressing::turnAll,
            onCompress = { onScreen(Screen.COMPRESS) },
            onJobs = { onScreen(Screen.JOBS) },
            onSettings = { onScreen(Screen.SETTINGS) },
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
