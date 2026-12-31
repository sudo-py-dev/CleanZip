package com.cleanzip.app.folders

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size

class MoreActions(
    val onNewFolder: () -> Unit = {},
    val onTest: () -> Unit = {},
    val onRepair: () -> Unit = {},
    val onConvert: () -> Unit = {},
    val onRename: () -> Unit = {},
    val onSend: () -> Unit = {},
    val onOpenWith: () -> Unit = {},
    val onInfo: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onJobs: () -> Unit = {},
    val onBenchmark: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

/** What can be done with the open archive, or with what is chosen. The rest is not in the menu. */
class Usable(
    /** A folder of the phone is shown. */
    val canMakeFolder: Boolean = false,
    /** An archive is open, and its files are known. */
    val hasArchive: Boolean = false,
    val canRepair: Boolean = false,
    val canRename: Boolean = false,
    val canSend: Boolean = false,
    /** One file is chosen, on the phone or in the archive. */
    val canOpenWith: Boolean = false,
) {
    val hasAny get() = canMakeFolder || hasArchive || canRepair || canRename || canSend || canOpenWith
}

/** The three dots, and what comes down from them. */
@Composable
internal fun MoreIcon(
    usable: Usable,
    actions: MoreActions,
    /** Null: it is in the bar now. */
    onSearch: (() -> Unit)?,
) = DotsMenu { then -> MoreLines(usable, actions, onSearch, then) }

/** The menu closes before what was pressed is done. */
@Composable
internal fun DotsMenu(content: @Composable ((() -> Unit) -> () -> Unit) -> Unit) =
    Box {
        var isOpen by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
        IconAction(R.drawable.ic_more, stringResource(R.string.more)) { isOpen = true }
        DropdownMenu(
            isOpen,
            { isOpen = false },
            Modifier.widthIn(min = Size.menu),
            shape = RoundedCornerShape(Corner.card),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            content { act ->
                {
                    isOpen = false
                    act()
                }
            }
        }
    }

@Composable
internal fun MoreLines(
    usable: Usable,
    actions: MoreActions,
    onSearch: (() -> Unit)?,
    then: (() -> Unit) -> () -> Unit = { it },
) {
    // These never change their place
    if (onSearch != null) MenuLine(R.drawable.ic_search, R.string.search, then(onSearch))
    MenuLine(R.drawable.ic_checklist, R.string.jobs, then(actions.onJobs))
    MenuLine(R.drawable.ic_speed, R.string.benchmark, then(actions.onBenchmark))
    MenuLine(R.drawable.ic_settings, R.string.settings, then(actions.onSettings))
    if (usable.hasAny) HorizontalDivider()
    if (usable.canMakeFolder) MenuLine(R.drawable.ic_folder_new, R.string.new_folder, then(actions.onNewFolder))
    if (usable.hasArchive) MenuLine(R.drawable.ic_verified, R.string.test, then(actions.onTest))
    if (usable.canRepair) MenuLine(R.drawable.ic_heal, R.string.repair, then(actions.onRepair))
    if (usable.hasArchive) MenuLine(R.drawable.ic_convert, R.string.convert, then(actions.onConvert))
    if (usable.canRename) MenuLine(R.drawable.ic_edit, R.string.rename, then(actions.onRename))
    if (usable.canOpenWith) MenuLine(R.drawable.ic_apps, R.string.open_with, then(actions.onOpenWith))
    if (usable.canSend) MenuLine(R.drawable.ic_share, R.string.send, then(actions.onSend))
    if (usable.hasArchive) MenuLine(R.drawable.ic_info, R.string.info, then(actions.onInfo))
}

@Composable
internal fun MenuLine(
    @DrawableRes icon: Int,
    text: Int,
    onClick: () -> Unit,
) = DropdownMenuItem(
    text = { Text(stringResource(text), style = MaterialTheme.typography.bodyLarge) },
    onClick = onClick,
    leadingIcon = { Icon(painterResource(icon), null) },
    colors = MenuDefaults.itemColors(leadingIconColor = MaterialTheme.colorScheme.secondary),
)
