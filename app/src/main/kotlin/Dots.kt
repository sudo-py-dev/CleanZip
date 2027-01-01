package com.cleanfolder.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.engine.Format
import com.cleanfolder.app.engine.Names
import com.cleanfolder.app.engine.isOneFile
import com.cleanfolder.app.folders.MoreActions
import com.cleanfolder.app.folders.Usable
import com.cleanfolder.app.inside.Node
import com.cleanfolder.app.inside.Tree
import java.io.File

/** The open archive, or the one thing that is chosen. */
internal fun DeskState.named() = opened?.item ?: picked?.singleOrNull()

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
        onFavorite = {
            val path = state.folder?.path
            if (path != null) {
                app.settings.change {
                    val all = it.favorites
                    it.copy(favorites = if (path in all) all - path else all + path)
                }
            }
        },
        onRefresh = desk::refresh,
        onHide = {
            desk.guarding.put(state.picked.orEmpty().toList())
            onScreen(Screen.SAFE)
        },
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

internal fun usable(
    state: DeskState,
    favorites: List<String> = emptyList(),
): Usable {
    val contents = state.opened?.inside?.contents
    val file = state.named()
    val isWhole = if (contents == null) file != null && !Names.isPart(file.name) else contents.isOneFile
    val picked =
        state.items
            .orEmpty()
            .filter { it.file in state.picked.orEmpty() }
    val isQuiet = state.opened == null && state.picked == null
    val own = state.folder?.takeIf { isQuiet && !state.isGuest }
    return Usable(
        canMakeFolder = own != null,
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
        isFavorite = own?.let { it.path in favorites },
        canRefresh = isQuiet,
        canHide = !state.isGuest && picked.isNotEmpty() && picked.none { one -> state.jobs.any { it.needs(one.file) } },
        canSend = contents?.isOneFile ?: (picked.isNotEmpty() && picked.none { it.isFolder }),
    )
}
