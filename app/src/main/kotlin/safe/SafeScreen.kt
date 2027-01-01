package com.cleanfolder.app.safe

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Guarded
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.desk.SafeLine
import com.cleanfolder.app.files.Wanted
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.ChosenPart
import com.cleanfolder.app.ui.ComesUp
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.LocalWanted
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.PageBar
import com.cleanfolder.app.ui.SearchBar
import com.cleanfolder.app.ui.Tool
import com.cleanfolder.app.ui.ToolRow
import com.cleanfolder.app.ui.short

class SafeActions(
    /** Files of the phone are chosen for it. */
    val onAdd: () -> Unit = {},
    val onOpen: (SafeLine) -> Unit = {},
    val onTurn: (SafeLine) -> Unit = {},
    val onTurnAll: () -> Unit = {},
    val onTakeOut: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPassword: () -> Unit = {},
    val onCode: () -> Unit = {},
    /** On or off. */
    val onFinger: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The open safe folder. It looks and works as every other folder. */
@Composable
fun SafeScreen(
    safe: Guarded,
    notice: Notice?,
    actions: SafeActions,
    /** What runs now. */
    jobs: (@Composable () -> Unit)? = null,
) {
    var text by remember { mutableStateOf<String?>(null) } // why: it can be a name from in here, so nobody saves it
    val leave = { text = null }
    val count = safe.chosen.size
    val title =
        when {
            count > 0 -> pluralStringResource(R.plurals.are_chosen, count, count)
            safe.way.isNotEmpty() -> short(safe.way.substringAfterLast('/'))
            else -> stringResource(R.string.safe_folder)
        }
    BackHandler(text != null && count == 0, leave)
    Page(
        title,
        bar = {
            val written = text
            if (written == null) {
                PageBar(title, actions.onBack) { Icons(safe, actions) { text = "" } }
            } else {
                SearchBar(
                    written,
                    stringResource(R.string.search_in, stringResource(R.string.safe_folder)),
                    { text = it },
                    leave,
                )
            }
        },
        foot = {
            if (notice != null) Buttons { NoticeLine(notice) }
            jobs?.let { Buttons(it) }
            ComesUp(count.takeIf { it > 0 && jobs == null }) { Tools(actions) }
        },
        isWide = true,
    ) { modifier ->
        Column(modifier) {
            val written = text
            val rest = Modifier.weight(1f)
            if (written == null) {
                Lines(safe, safe.lines, actions, rest, hasHead = safe.way.isEmpty())
                return@Column
            }
            ChosenPart(count, actions.onBack)
            val wanted = Wanted(written)
            val found = remember(safe.kept, written) { if (wanted.isEmpty) null else safe.search(wanted::fits) }
            when {
                found == null -> Lines(safe, safe.lines, actions, rest)
                found.isEmpty() -> Message(R.drawable.ic_search, stringResource(R.string.nothing_found), rest)
                else ->
                    CompositionLocalProvider(LocalWanted provides wanted) {
                        Lines(safe, found, actions, rest, hasPlace = true)
                    }
            }
        }
    }
}

/** All is chosen with one touch as soon as something is. Before that, more comes in. */
@Composable
private fun Icons(
    safe: Guarded,
    actions: SafeActions,
    onSearch: () -> Unit,
) {
    if (safe.chosen.isNotEmpty()) {
        return IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), onClick = actions.onTurnAll)
    }
    IconAction(R.drawable.ic_add_circle, stringResource(R.string.add_files), onClick = actions.onAdd)
    if (safe.lines.isNotEmpty()) {
        IconAction(R.drawable.ic_search, stringResource(R.string.search), onClick = onSearch)
    }
    DotsMenu { then ->
        if (safe.lines.isNotEmpty()) {
            MenuLine(R.drawable.ic_select_all, R.string.choose_all, then(actions.onTurnAll))
            HorizontalDivider()
        }
        if (safe.canHaveFinger) {
            val finger = if (safe.hasFinger) R.string.finger_off else R.string.finger_on
            MenuLine(R.drawable.ic_fingerprint, finger, then(actions.onFinger))
        }
        MenuLine(R.drawable.ic_key, R.string.change_password, then(actions.onPassword))
        MenuLine(R.drawable.ic_description, R.string.new_code, then(actions.onCode))
    }
}

@Composable
private fun Tools(actions: SafeActions) =
    ToolRow(
        listOf(
            Tool(R.drawable.ic_extract, stringResource(R.string.take_out), actions.onTakeOut),
            Tool(R.drawable.ic_delete, stringResource(R.string.delete), actions.onDelete),
        ),
    )
