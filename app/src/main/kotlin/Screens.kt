package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.browse
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.rememberDraft
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.QuestionDialog
import com.cleanzip.app.engine.Amount
import com.cleanzip.app.engine.sizeOf
import com.cleanzip.app.jobs.JobsActions
import com.cleanzip.app.jobs.JobsScreen
import com.cleanzip.app.live.Live
import com.cleanzip.app.ui.Stage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal enum class Screen { FOLDERS, EXTRACT, COMPRESS, CONVERT, JOBS, BENCHMARK, SETTINGS, HELP, BIN, NAMES, FILL }

private const val COMING = "coming"
private const val SEARCH = "search"
private const val VIEW = "view"
private const val WRITE = "write"
private const val READ = "read"
private const val STUDY = "study"

/** Goes from one screen to the other, and brings each press to the desk. */
@Composable
internal fun Screens(desk: Desk) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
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
        desk.finding.leave()
        desk.showing.leave()
        desk.writing.leave()
        desk.reading.leave()
        desk.studying.leave()
        desk.filling.leave()
        app.jump.value = null
    }
    val live = remember { Live() }
    val toFolders = { screen = Screen.FOLDERS }
    TakeLink(desk) {
        desk.showing.leave()
        desk.writing.leave()
        desk.reading.leave()
        desk.studying.leave()
        desk.filling.leave()
        toFolders()
    }
    val picked = state.picked.orEmpty()
    // After Android closed the app nothing is chosen any more
    LaunchedEffect(picked.isEmpty()) {
        if (picked.isEmpty() && (screen == Screen.COMPRESS || screen == Screen.NAMES)) toFolders()
    }
    val coming = state.coming
    val found by desk.finding.state.collectAsStateWithLifecycle()
    val shown by desk.showing.state.collectAsStateWithLifecycle()
    val written by desk.writing.state.collectAsStateWithLifecycle()
    val read by desk.reading.state.collectAsStateWithLifecycle()
    val study by desk.studying.state.collectAsStateWithLifecycle()
    val stage =
        when {
            coming != null -> COMING
            shown != null -> VIEW
            written != null -> WRITE
            read != null -> READ
            study != null -> STUDY
            screen == Screen.FOLDERS && found != null -> SEARCH
            else -> screen.name
        }
    // Who comes back finds the list where it was
    val places = rememberSaveableStateHolder()
    LaunchedEffect(found == null) { if (found == null) places.removeState(SEARCH) }
    LaunchedEffect(stage) { if (stage == Screen.FOLDERS.name) places.removeState(Screen.FILL.name) }
    Stage(stage, if (stage == Screen.FOLDERS.name) 0 else 1, home = Screen.FOLDERS.name) {
        when {
            coming != null -> ComingScreen(coming, desk.visiting::stop)
            shown != null -> shown?.let { ViewPart(desk, it, state.notice, toFolders) }
            written != null -> written?.let { WritePart(desk, it, state.notice) }
            read != null -> read?.let { PdfPart(desk, it, state.notice) }
            study != null -> study?.let { OfficePart(desk, it, state.notice) }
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
                val stuff = stuffOf(sources, amountOf(sources))
                CompressScreen(stuff, toFolders, {
                    desk.compressing.start(it)
                    toFolders()
                    askForNotes()
                }, rememberDraft(stuff, settings.format))
            }
            screen == Screen.NAMES && picked.isNotEmpty() -> NamesPart(desk, picked, toFolders)
            screen == Screen.EXTRACT -> ExtractPart(desk, state, toFolders) { toFolders().also { askForNotes() } }
            screen == Screen.CONVERT -> ConvertPart(desk, state, toFolders) { toFolders().also { askForNotes() } }
            screen == Screen.BIN ->
                // Who came from what fills the phone goes back there
                BinPart(desk, state.notice) {
                    screen = if (desk.filling.state.value == null) Screen.FOLDERS else Screen.FILL
                }
            screen == Screen.FILL ->
                places.SaveableStateProvider(stage) {
                    FillPart(desk, state.notice, { screen = Screen.BIN }, toFolders)
                }
            screen == Screen.BENCHMARK -> BenchmarkPart(desk, toFolders)
            screen == Screen.SETTINGS || screen == Screen.HELP -> {
                // Another order, or hidden files: the list is read again
                val leave = { toFolders().also { desk.refresh() } }
                if (screen == Screen.HELP) HelpPart(leave) else SettingsPart(leave)
            }
            found != null -> found?.let { places.SaveableStateProvider(SEARCH) { SearchPart(desk, it, state.notice) } }
            else -> {
                places.SaveableStateProvider(stage) { Files(desk, state, askForNotes, live) { screen = it } }
                if (state.question == null) {
                    UpdateNotice { if (!context.browse(it)) desk.say(Notice.NoApp) }
                }
            }
        }
    }
    OpenPart(desk, state)
    LockedPdf(desk)
    state.question?.let {
        QuestionDialog(it, questionActions(desk, state.opened?.item))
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
