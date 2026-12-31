package com.cleanzip.app.folders

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.isCarrying
import com.cleanzip.app.jobs.howFar
import com.cleanzip.app.jobs.titleOf
import com.cleanzip.app.live.BarActions
import com.cleanzip.app.live.Live
import com.cleanzip.app.live.LiveBar
import com.cleanzip.app.live.ParcelTool
import com.cleanzip.app.live.PlainTool
import com.cleanzip.app.live.Stage
import com.cleanzip.app.live.Tool
import com.cleanzip.app.live.stage
import com.cleanzip.app.ui.Lines

/** The bar of the list and of an archive, with the same tools in the same places. */
@Composable
internal fun FilesBar(
    title: String,
    live: Live,
    state: DeskState,
    actions: FoldersActions,
    usable: Usable,
    onSearch: () -> Unit = actions.more.onSearch,
    /** Back is there in an archive, the menu in the list. */
    onBack: (() -> Unit)? = null,
) {
    val stage = live.stage(state)
    val shown = state.nextJob ?: state.jobs.find { it.id == live.shown }
    val text =
        when {
            stage == Stage.DONE -> stringResource(R.string.done)
            stage == Stage.WORKING && shown != null -> titleOf(shown)
            else -> title
        }
    val bar =
        when {
            stage == Stage.CHOOSING || state.isChoosing ->
                BarActions(
                    Lines.CROSS,
                    stringResource(R.string.leave_choosing),
                    actions.onLeavePicking,
                    actions.onStopJob,
                )
            onBack != null -> BarActions(Lines.BACK, stringResource(R.string.back), onBack, actions.onStopJob)
            else -> BarActions(Lines.MENU, stringResource(R.string.menu), actions.onSide, actions.onStopJob)
        }
    val about = if (stage == Stage.WORKING && shown != null) howFar(shown.work) else null
    LiveBar(
        text,
        about,
        live,
        state,
        toolsFor(state, actions, usable),
        bar,
    ) { MoreIcon(usable, actions.more, onSearch) }
}

@Composable
private fun toolsFor(
    state: DeskState,
    actions: FoldersActions,
    usable: Usable,
): List<Tool> {
    val isInside = state.opened != null
    if (state.isCarrying && !isInside) {
        val make =
            Tool(stringResource(R.string.new_folder), actions.more.onNewFolder) { PlainTool(R.drawable.ic_folder_new) }
        return if (usable.canMakeFolder) listOf(make) else emptyList()
    }
    val picked = state.picked.orEmpty()
    // Only archives want to be opened. It stays as it was while the bar closes
    var isExtracting by remember { mutableStateOf(true) } // why: Compose keeps it in here
    if (isInside || picked.isNotEmpty()) isExtracting = isInside || state.pickedArchives.size == picked.size
    val primary = MaterialTheme.colorScheme.primary
    val add = stringResource(if (isInside) R.string.add else R.string.compress)
    val take = { icon: Int, isMove: Boolean, name: String ->
        Tool(name, { actions.onTake(isMove) }, isMain = isMove && !isExtracting, isExtra = true) { PlainTool(icon) }
    }
    val copy = take(R.drawable.ic_copy, false, stringResource(R.string.copy))
    val move = take(R.drawable.ic_move, true, stringResource(R.string.move))
    return listOfNotNull(
        Tool(add, actions.onAdd) { ParcelTool(primary) },
        Tool(stringResource(R.string.extract), actions.onExtract, isMain = isExtracting, isShy = !isExtracting) {
            PlainTool(R.drawable.ic_extract)
        },
        copy.takeUnless { isInside },
        move.takeUnless { isInside },
        Tool(stringResource(R.string.delete), actions.onDelete) { PlainTool(R.drawable.ic_delete) },
    )
}
