package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Kind
import com.cleanzip.app.fill.AppsScreen
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.home.Around
import com.cleanzip.app.home.HomeActions
import com.cleanzip.app.home.HomeScreen
import com.cleanzip.app.jobs.JobStrip
import kotlinx.coroutines.launch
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
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val open = { place: File ->
        if (place.isFile) desk.show(place) else desk.go(place)
        track.toFolders(from = if (place.isFile) place.parentFile else place)
    }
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
            onSide = { scope.launch { drawer.open() } },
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
            onBin = { track.go(Screen.BIN) },
            onClean = { track.go(Screen.CLEAN) },
            onFolder = open,
        )
    SidePart(drawer, desk, null, open, track) {
        HomeScreen(
            home,
            around,
            state.notice,
            actions,
            state.nextJob?.let { job ->
                {
                    JobStrip(
                        job,
                        state.jobs.count { it.isOpen } - 1,
                        { track.go(Screen.JOBS) },
                    ) { desk.jobs.stop(job.id) }
                }
            },
        )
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
