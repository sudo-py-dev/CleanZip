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

/** What can be done with the open archive, or with what is chosen. The rest is grey. */
class Usable(
    /** An archive is open, and its files are known. */
    val hasArchive: Boolean = false,
    val canRepair: Boolean = false,
    val canRename: Boolean = false,
    val canSend: Boolean = false,
    /** One file is chosen, on the phone or in the archive. */
    val canOpenWith: Boolean = false,
)

/** The three dots, and what comes down from them. */
@Composable
internal fun MoreIcon(
    usable: Usable,
    actions: MoreActions,
    onSearch: () -> Unit = actions.onSearch,
) = Box {
    var isOpen by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    IconAction(R.drawable.ic_more, stringResource(R.string.more)) { isOpen = true }
    DropdownMenu(
        isOpen,
        { isOpen = false },
        Modifier.widthIn(min = Size.menu),
        shape = RoundedCornerShape(Corner.card),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        MoreLines(usable, actions, onSearch) { isOpen = false }
    }
}

@Composable
internal fun MoreLines(
    usable: Usable,
    actions: MoreActions,
    onSearch: () -> Unit,
    onClose: () -> Unit,
) {
    val then = { act: () -> Unit ->
        {
            onClose()
            act()
        }
    }
    val isReady = usable.hasArchive
    Line(R.drawable.ic_verified, R.string.test, then(actions.onTest), isReady)
    Line(R.drawable.ic_heal, R.string.repair, then(actions.onRepair), usable.canRepair)
    Line(R.drawable.ic_convert, R.string.convert, then(actions.onConvert), isReady)
    Line(R.drawable.ic_edit, R.string.rename, then(actions.onRename), usable.canRename)
    Line(R.drawable.ic_apps, R.string.open_with, then(actions.onOpenWith), usable.canOpenWith)
    Line(R.drawable.ic_share, R.string.send, then(actions.onSend), usable.canSend)
    Line(R.drawable.ic_info, R.string.info, then(actions.onInfo), isReady)
    HorizontalDivider()
    Line(R.drawable.ic_search, R.string.search, then(onSearch))
    Line(R.drawable.ic_checklist, R.string.jobs, then(actions.onJobs))
    Line(R.drawable.ic_speed, R.string.benchmark, then(actions.onBenchmark))
    Line(R.drawable.ic_settings, R.string.settings, then(actions.onSettings))
}

@Composable
private fun Line(
    @DrawableRes icon: Int,
    text: Int,
    onClick: () -> Unit,
    isOn: Boolean = true,
) = DropdownMenuItem(
    text = { Text(stringResource(text), style = MaterialTheme.typography.bodyLarge) },
    onClick = onClick,
    leadingIcon = { Icon(painterResource(icon), null) },
    enabled = isOn,
    colors = MenuDefaults.itemColors(leadingIconColor = MaterialTheme.colorScheme.secondary),
)
