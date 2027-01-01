package com.cleanfolder.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.bin.BinActions
import com.cleanfolder.app.bin.BinScreen
import com.cleanfolder.app.compress.CompressScreen
import com.cleanfolder.app.compress.rememberDraft
import com.cleanfolder.app.compress.stuffOf
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.engine.Facts
import com.cleanfolder.app.tools.BenchmarkScreen
import com.cleanfolder.app.tools.FactsSheet
import com.cleanfolder.app.tools.FolderDialog
import com.cleanfolder.app.tools.RenameDialog

/** What lies over the folders. */
internal enum class Over { INFO, RENAME, FOLDER }

@Composable
internal fun ToolsOver(
    over: Over,
    desk: Desk,
    state: DeskState,
    onClose: () -> Unit,
) {
    if (over == Over.FOLDER) {
        val folder = state.folder ?: return LaunchedEffect(Unit) { onClose() }
        return FolderDialog(folder, desk.picking::newFolder, onClose)
    }
    val file = state.named() ?: return LaunchedEffect(Unit) { onClose() }
    when (over) {
        Over.INFO -> {
            val facts by produceState<Facts?>(null, state.opened?.inside) {
                value = desk.tools.facts() ?: return@produceState onClose()
            }
            facts?.let { FactsSheet(file.name, it, onClose) }
        }
        else -> {
            RenameDialog(file, {
                if (state.opened != null) desk.changing.rename(it) else desk.picking.rename(file, it)
            }, onClose)
        }
    }
}

/** Another archive out of the open one. */
@Composable
internal fun ConvertPart(
    desk: Desk,
    state: DeskState,
    onBack: () -> Unit,
    onStarted: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as CleanFolderApp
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
internal fun BenchmarkPart(
    desk: Desk,
    onBack: () -> Unit,
) {
    val measured by desk.benchmark.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { desk.benchmark.open() }
    val leave = {
        desk.benchmark.stop()
        onBack()
    }
    SideEffect { Place.screen = "benchmark" }
    BackHandler(onBack = leave)
    BenchmarkScreen(measured, desk.benchmark::start, desk.benchmark::stop, leave)
}

@Composable
internal fun BinPart(
    desk: Desk,
    notice: Notice?,
    onBack: () -> Unit,
) {
    val binning = desk.binning
    val bin by binning.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { binning.open() }
    SideEffect { Place.screen = "bin" }
    // As in the folders, Back first ends the choosing
    val leave = { if (bin.chosen.isEmpty()) onBack() else binning.chooseNone() }
    BackHandler(onBack = leave)
    val actions =
        BinActions(
            onTurn = binning::turn,
            onHint = { desk.say(Notice.TickFirst) },
            onTurnAll = binning::turnAll,
            onPutBack = binning::putBack,
            onDelete = binning::delete,
            onBack = leave,
        )
    BinScreen(bin, notice, actions)
}
