package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.bin.BinActions
import com.cleanzip.app.bin.BinScreen
import com.cleanzip.app.compress.CompressScreen
import com.cleanzip.app.compress.rememberDraft
import com.cleanzip.app.compress.stuffOf
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.engine.Facts
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Names
import com.cleanzip.app.engine.isOneFile
import com.cleanzip.app.folders.MoreActions
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.tools.BenchmarkScreen
import com.cleanzip.app.tools.FactsSheet
import com.cleanzip.app.tools.FolderDialog
import com.cleanzip.app.tools.RenameDialog
import java.io.File

/** What lies over the folders. */
internal enum class Over { INFO, RENAME, FOLDER }

/** The open archive, or the one thing that is chosen. */
private fun DeskState.named() = opened?.item ?: picked?.singleOrNull()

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

/** What the three dots do. */
@Composable
internal fun moreActions(
    desk: Desk,
    state: DeskState,
    onOver: (Over) -> Unit,
    onScreen: (Screen) -> Unit,
): MoreActions {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    return MoreActions(
        onNewFolder = { onOver(Over.FOLDER) },
        onTest = desk.tools::test,
        onRepair = { state.opened?.let { desk.tools.mend(it.item) } },
        onConvert = { onScreen(Screen.CONVERT) },
        onRename = { if (state.named() == null) onScreen(Screen.NAMES) else onOver(Over.RENAME) },
        onSend = {
            val files = state.opened?.let { listOf(it.item) } ?: state.picked.orEmpty().toList()
            if (!context.send(files)) desk.say(Notice.NoApp)
        },
        onOpenWith = {
            val file = state.picked?.singleOrNull()
            val inside = state.chosenNode()
            if (file != null) app.openings.open(context, file, asks = true)
            if (inside != null) desk.viewing.open(inside, asks = true)
        },
        onInfo = { onOver(Over.INFO) },
        onSearch = { desk.finding.begin(state.folder) },
        onJobs = { onScreen(Screen.JOBS) },
        onBenchmark = { onScreen(Screen.BENCHMARK) },
        onSettings = { onScreen(Screen.SETTINGS) },
    )
}

/** The one file that is chosen in the open archive. */
private fun DeskState.chosenNode(): Node? {
    val one = opened?.chosen?.singleOrNull() ?: return null
    return opened.inside?.let { Tree.fileWith(it.root, one) }
}

private fun isPartOrInUse(
    file: File,
    state: DeskState,
) = Names.isPart(file.name) || state.jobs.any { it.needs(file) }

internal fun usable(state: DeskState): Usable {
    val contents = state.opened?.inside?.contents
    val file = state.named()
    val isWhole = if (contents == null) file != null && !Names.isPart(file.name) else contents.isOneFile
    val picked =
        state.items
            .orEmpty()
            .filter { it.file in state.picked.orEmpty() }
    return Usable(
        canMakeFolder = state.folder != null && !state.isGuest && state.opened == null && state.picked == null,
        hasArchive = contents != null,
        canRepair = !state.isGuest && contents?.format == Format.ZIP,
        canRename =
            when {
                state.isGuest -> false
                file != null -> isWhole && state.jobs.none { it.needs(file) }
                // A part of an archive finds the others by its name
                else -> picked.size > 1 && picked.none { one -> isPartOrInUse(one.file, state) }
            },
        canOpenWith = picked.singleOrNull()?.isFolder == false || state.opened?.chosen?.size == 1,
        canSend = contents?.isOneFile ?: (picked.isNotEmpty() && picked.none { it.isFolder }),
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
