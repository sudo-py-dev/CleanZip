package com.cleanfolder.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Space
import com.cleanfolder.app.files.spaceOf
import com.cleanfolder.app.fill.AppsScreen
import com.cleanfolder.app.folders.wayTo
import com.cleanfolder.app.home.Around
import com.cleanfolder.app.home.HistoryScreen
import com.cleanfolder.app.home.HomeActions
import com.cleanfolder.app.home.HomeMenu
import com.cleanfolder.app.home.HomeScreen
import com.cleanfolder.app.home.Storage
import com.cleanfolder.app.jobs.JobButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Connects the main screen with the phone. Every folder and file that it shows is one touch away. */
@Composable
internal fun HomePart(
    desk: Desk,
    state: DeskState,
    track: Track,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val home by desk.homing.state.collectAsStateWithLifecycle()
    val bin by desk.binning.state.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    // Something can be new, also when the person only comes back to the app
    LifecycleResumeEffect(Unit) {
        desk.homing.look()
        desk.binning.read()
        onPauseOrDispose {}
    }
    SideEffect { Place.screen = "home" }
    val open = { place: File -> desk.goTo(place, track) }
    val around =
        Around(
            storagesOf(app, home),
            settings.favorites.map { File(it) to wayTo(File(it)) },
            bin.items
                .orEmpty()
                .ifEmpty { null }
                ?.sumOf { it.size },
        )
    val actions =
        HomeActions(
            onSearch = { desk.finding.begin(null) },
            onItem = {
                if (it.kind == Kind.ARCHIVE) {
                    open(it.file)
                } else {
                    app.open(context, it, home.sight?.recent.orEmpty(), canChange = true)
                }
            },
            onGroup = {
                desk.go(it)
                track.toFolders()
            },
            onDownloads = { app.folders.start()?.let(open) },
            onApps = { track.go(Screen.APPS) },
            onSafe = track::toSafe,
            onBin = { track.go(Screen.BIN) },
            onClean = { track.go(Screen.CLEAN) },
            onFolder = open,
            menu =
                HomeMenu(
                    onJobs = { track.go(Screen.JOBS) },
                    onHistory = { track.go(Screen.HISTORY) }.takeIf { settings.listing.hasHistory },
                    onBenchmark = { track.go(Screen.BENCHMARK) },
                    onSettings = { track.go(Screen.SETTINGS) },
                    onHelp = { track.go(Screen.HELP) },
                ),
        )
    HomeScreen(
        home,
        around,
        state.notice,
        actions,
        nextJob(desk, state, track),
    )
}

/** The button of what runs now. Null: nothing does. */
internal fun nextJob(
    desk: Desk,
    state: DeskState,
    track: Track,
): (@Composable () -> Unit)? {
    val job = state.nextJob ?: return null
    return {
        JobButton(job, state.jobs.count { it.isOpen } - 1, { track.go(Screen.JOBS) }) { desk.jobs.stop(job.id) }
    }
}

/** A folder or an archive of the phone. Back leads out of it to the main screen. */
private fun Desk.goTo(
    place: File,
    track: Track,
) {
    if (place.isFile) show(place) else go(place)
    track.toFolders(from = if (place.isFile) place.parentFile else place)
}

/** What was deleted meanwhile leads nowhere, so it is not shown. */
@Composable
internal fun HistoryPart(
    desk: Desk,
    track: Track,
) {
    val app = LocalContext.current.applicationContext as CleanFolderApp
    val kept by app.history.places.collectAsStateWithLifecycle()
    val places by produceState<List<File>?>(null, kept) {
        value = withContext(Dispatchers.IO) { kept.filter { it.exists() } }
    }
    SideEffect { Place.screen = "history" }
    BackHandler(onBack = track::back)
    HistoryScreen(places?.map { it to wayTo(it) }, { desk.goTo(it, track) }, track::back)
}

/** It is counted anew for each [time] that the files were counted. */
@Composable
private fun storagesOf(
    app: CleanFolderApp,
    time: Any,
): List<Storage> {
    val phone = stringResource(R.string.phone)
    val card = stringResource(R.string.memory_card)
    val all by produceState(emptyList<Pair<Item, Space?>>(), time) {
        value =
            withContext(Dispatchers.IO) {
                app.folders
                    .list(null)
                    .orEmpty()
                    .map { it to spaceOf(it.file) }
            }
    }
    return all.map { (item, space) ->
        val isCard = item.kind == Kind.CARD
        Storage(item.file, if (isCard) card else phone, isCard, space)
    }
}

@Composable
internal fun AppsPart(
    desk: Desk,
    onBack: () -> Unit,
) {
    val apps by desk.homing.apps.collectAsStateWithLifecycle()
    SideEffect { Place.screen = "apps" }
    BackHandler(onBack = onBack)
    // Back from Android, where the person removed one or allowed to see their size
    LifecycleResumeEffect(Unit) {
        desk.homing.readApps()
        onPauseOrDispose {}
    }
    AppsScreen(apps, appActions(desk), onBack)
}
