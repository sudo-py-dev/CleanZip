package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.rememberDraft
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.engine.Facts
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.isOneFile
import com.cleanzip.app.folders.MoreActions
import com.cleanzip.app.folders.MoreSheet
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.tools.FactsSheet
import com.cleanzip.app.tools.FavoritesSheet
import com.cleanzip.app.tools.RenameDialog
import com.cleanzip.app.tools.SpeedScreen
import java.io.File

/** What lies over the folders. */
internal enum class Over { MORE, INFO, RENAME, FAVORITES }

/** The three dots, and what comes from them. [into] is the folder in the archive that is on the screen. */
@Composable
internal fun ToolsOver(
    over: Over,
    desk: Desk,
    state: DeskState,
    into: String,
    onOver: (Over?) -> Unit,
    onScreen: (Screen) -> Unit,
) {
    val close = { onOver(null) }
    val archive = state.opened?.item
    when (over) {
        Over.MORE -> {
            val actions =
                MoreActions(
                    onInfo = { onOver(Over.INFO) },
                    onTest = desk.tools::test,
                    onAdd = { desk.changing.beginAdding(into) },
                    onDelete = desk.changing::delete,
                    onConvert = { onScreen(Screen.CONVERT) },
                    onRepair = { archive?.let(desk.tools::mend) },
                    onRename = { onOver(Over.RENAME) },
                    onFavorites = { onOver(Over.FAVORITES) },
                    onJobs = { onScreen(Screen.JOBS) },
                    onSpeed = { onScreen(Screen.SPEED) },
                    onSettings = { onScreen(Screen.SETTINGS) },
                )
            MoreSheet(actions, usable(state), close)
        }
        Over.INFO -> {
            val facts by produceState<Facts?>(null, state.opened?.inside) {
                value =
                    desk.tools.facts() ?: return@produceState close()
            }
            val known = facts
            if (known != null && archive != null) FactsSheet(archive.name, known, close)
        }
        Over.RENAME ->
            if (archive !=
                null
            ) {
                RenameDialog(archive, desk.changing::rename, close)
            } else {
                LaunchedEffect(Unit) { close() }
            }
        Over.FAVORITES -> Favorites(desk, state.folder, close)
    }
}

/** Null when no archive is open, or when it is not read yet. */
@Composable
private fun usable(state: DeskState): Usable? {
    val app = LocalContext.current.applicationContext as CleanZipApp
    val opened = state.opened ?: return null
    val contents = opened.inside?.contents ?: return null
    val isLent = app.folders.isGuest(opened.item.parentFile)
    return Usable(
        opened.item.name,
        opened.chosen.size,
        isLent,
        contents.format != null,
        canRepair = !isLent && contents.format == Format.ZIP,
        canRename = !isLent && contents.isOneFile && state.jobs.none { it.needs(opened.item) },
    )
}

@Composable
private fun Favorites(
    desk: Desk,
    here: File?,
    onClose: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as CleanZipApp
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val change = { how: (List<String>) -> List<String> ->
        app.settings.change { it.copy(favorites = how(it.favorites)) }
    }
    val isNew = here != null && here.path !in settings.favorites && !app.folders.isGuest(here)
    FavoritesSheet(
        settings.favorites.map { File(it) to wayTo(File(it)) },
        if (isNew) wayTo(here) else null,
        onOpen = desk::go,
        onAdd = { if (here != null) change { it + here.path } },
        onRemove = { gone -> change { it - gone.path } },
        onClose,
    )
}

/** Another archive out of the open one. */
@Composable
internal fun ConvertPart(
    desk: Desk,
    state: DeskState,
    onBack: () -> Unit,
    onStarted: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as CleanZipApp
    val opened = state.opened
    val contents = opened?.inside?.contents
    val folder = opened?.let { app.folders.besides(it.item) }
    if (contents == null || folder == null) return LaunchedEffect(Unit) { onBack() }
    SideEffect { Place.screen = "convert" }
    BackHandler(onBack = onBack)
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val stuff = stuffOf(opened.item, contents, folder)
    CompressScreen(stuff, onBack, {
        desk.tools.convert(it)
        onStarted()
    }, rememberDraft(stuff, settings.format))
}

@Composable
internal fun SpeedPart(
    desk: Desk,
    onBack: () -> Unit,
) {
    val measured by desk.speed.state.collectAsStateWithLifecycle()
    val leave = {
        desk.speed.stop()
        onBack()
    }
    SideEffect { Place.screen = "speed" }
    BackHandler(onBack = leave)
    SpeedScreen(measured, desk.speed::start, desk.speed::stop, leave)
}
