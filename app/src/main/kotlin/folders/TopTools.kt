package com.cleanzip.app.folders

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.jobs.howFar
import com.cleanzip.app.jobs.titleOf
import com.cleanzip.app.live.BarActions
import com.cleanzip.app.live.Lines
import com.cleanzip.app.live.Live
import com.cleanzip.app.live.LiveBar
import com.cleanzip.app.live.ParcelTool
import com.cleanzip.app.live.PlainTool
import com.cleanzip.app.live.Stage
import com.cleanzip.app.live.Tool
import com.cleanzip.app.live.stage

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
    val picked = state.picked.orEmpty()
    // Only archives are chosen: they want to be opened. Anything else wants to become one
    val isExtracting = isInside || picked.isEmpty() || state.pickedArchives.size == picked.size
    val primary = MaterialTheme.colorScheme.primary
    val add = stringResource(if (isInside) R.string.add else R.string.compress)
    val send =
        Tool(stringResource(R.string.send), actions.more.onSend, isOn = usable.canSend, isExtra = true) {
            PlainTool(R.drawable.ic_share)
        }
    return listOfNotNull(
        Tool(add, actions.onAdd, isMain = !isExtracting) { ParcelTool(primary) },
        Tool(stringResource(R.string.extract), actions.onExtract, isMain = isExtracting) {
            PlainTool(R.drawable.ic_extract)
        },
        send.takeUnless { isInside },
        Tool(stringResource(R.string.delete), actions.onDelete) { PlainTool(R.drawable.ic_delete) },
    )
}
