package com.cleanfolder.app.folders

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.isCarrying
import com.cleanfolder.app.ui.Bar
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.LineIcon
import com.cleanfolder.app.ui.Lines
import com.cleanfolder.app.ui.theme.Motion

/** The bar of a folder and of an archive. While files are chosen it has a soft color, and the cross lets go of them. */
@Composable
internal fun FilesBar(
    title: String,
    state: DeskState,
    actions: FoldersActions,
    usable: Usable,
    onBack: () -> Unit,
    /** Chooses everything that is shown. Null: only a part of it is. */
    onAll: (() -> Unit)?,
    /** Null: the person searches already. */
    onSearch: (() -> Unit)? = actions.more.onSearch,
) {
    val colors = MaterialTheme.colorScheme
    val isChoosing = state.isChoosing
    val color by animateColorAsState(
        if (isChoosing) colors.secondaryContainer else colors.background,
        Motion.calm(),
        label = "bar",
    )
    val start = @Composable {
        if (isChoosing) {
            LineIcon(Lines.CROSS, stringResource(R.string.leave_choosing), actions.onLeavePicking)
        } else {
            LineIcon(Lines.BACK, stringResource(R.string.back), onBack)
        }
    }
    Bar(title, start, {
        when {
            isChoosing ->
                onAll?.let { IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), onClick = it) }
            state.isCarrying && state.opened == null ->
                if (usable.canMakeFolder) {
                    val name = stringResource(R.string.new_folder)
                    IconAction(R.drawable.ic_folder_new, name, onClick = actions.more.onNewFolder)
                }
            else -> {
                if (usable.hasArchive && !state.isGuest && onSearch != null) {
                    IconAction(R.drawable.ic_add_circle, stringResource(R.string.add), onClick = actions.onAdd)
                }
                onSearch?.let { IconAction(R.drawable.ic_search, stringResource(R.string.search), onClick = it) }
            }
        }
        if (!state.isGathering) MoreIcon(usable, actions.more, onSearch.takeIf { isChoosing })
    }, color)
}
