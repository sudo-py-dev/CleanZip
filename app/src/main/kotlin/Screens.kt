package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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

private const val COMING = "coming"
private const val SEARCH = "search"
private const val VIEW = "view"
private const val WRITE = "write"
private const val READ = "read"
private const val STUDY = "study"

/** All that is behind the main screen and the folders. */
private const val DEEP = 2

/** Goes from one screen to the other, and brings each press to the desk. */
@Composable
internal fun Screens(desk: Desk) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val state by desk.state.collectAsStateWithLifecycle()
    val track = rememberTrack()
    val screen = track.now
    val askForNotes = rememberNoteQuestion()
    val jump by app.jump.collectAsStateWithLifecycle()
    LaunchedEffect(jump) {
        when (jump ?: return@LaunchedEffect) {
            Jumps.OPEN -> desk.start().also { track.toFolders(null) }
            Jumps.COMPRESS -> desk.compressing.begin().also { track.toFolders(null) }
            Jumps.JOBS -> track.go(Screen.JOBS)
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
    val toFolders = { track.toFolders() }
    val back = track::back
    TakeLink(desk) {
        desk.showing.leave()
        desk.writing.leave()
        desk.reading.leave()
        desk.studying.leave()
        desk.filling.leave()
        track.toFolders(null)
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
            found != null && (screen == Screen.HOME || screen == Screen.FOLDERS) -> SEARCH
            else -> screen.name
        }
    // Who comes back finds the list where it was
    val places = rememberSaveableStateHolder()
    LaunchedEffect(found == null) { if (found == null) places.removeState(SEARCH) }
    LaunchedEffect(stage) {
        if (!track.isOn(Screen.FILL)) places.removeState(Screen.FILL.name)
        if (!track.isOn(Screen.CLEAN)) places.removeState(Screen.CLEAN.name)
    }
    val depth = listOf(Screen.HOME.name, Screen.FOLDERS.name).indexOf(stage).let { if (it < 0) DEEP else it }
    val hasMenu = stage == Screen.HOME.name || (stage == Screen.FOLDERS.name && state.group == null)
    Stage(stage, depth, hasMenu) {
        when {
            coming != null -> ComingScreen(coming, desk.visiting::stop)
            shown != null -> shown?.let { ViewPart(desk, it, state.notice, toFolders) }
            written != null -> written?.let { WritePart(desk, it, state.notice) }
            read != null -> read?.let { PdfPart(desk, it, state.notice) }
            study != null -> study?.let { OfficePart(desk, it, state.notice) }
            screen == Screen.JOBS -> {
                SideEffect { Place.screen = "jobs" }
                BackHandler(onBack = back)
                val actions =
                    JobsActions(
                        onOpen = { desk.showMade(it).also { toFolders() } },
                        onStop = { desk.jobs.stop(it.id) },
                        onClear = desk.jobs::forgetEnded,
                        onBack = back,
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
            screen == Screen.EXTRACT -> ExtractPart(desk, state, back) { toFolders().also { askForNotes() } }
            screen == Screen.CONVERT -> ConvertPart(desk, state, back) { toFolders().also { askForNotes() } }
            screen == Screen.BIN -> BinPart(desk, state.notice, back)
            screen == Screen.APPS -> AppsPart(desk, back)
            screen == Screen.FILL || screen == Screen.CLEAN ->
                places.SaveableStateProvider(stage) { FillPart(desk, state.notice, track) }
            screen == Screen.BENCHMARK -> BenchmarkPart(desk, back)
            screen == Screen.SETTINGS || screen == Screen.HELP -> {
                // Another order, or hidden files: the list is read again
                val leave = { back().also { desk.refresh() } }
                if (screen == Screen.HELP) HelpPart(leave) else SettingsPart(leave)
            }
            found != null ->
                found?.let {
                    places.SaveableStateProvider(
                        SEARCH,
                    ) { SearchPart(desk, it, state.notice) { track.toFolders(null) } }
                }
            screen == Screen.FOLDERS ->
                places.SaveableStateProvider(
                    stage,
                ) { Files(desk, state, askForNotes, live, track) }
            else -> {
                places.SaveableStateProvider(stage) { HomePart(desk, state, track) }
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
