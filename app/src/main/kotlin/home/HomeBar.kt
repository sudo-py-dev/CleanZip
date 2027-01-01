package com.cleanfolder.app.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.cleanfolder.app.R
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.ui.PillBar
import com.cleanfolder.app.ui.SearchHint
import com.cleanfolder.app.ui.SearchSign
import com.cleanfolder.app.ui.theme.Space

/** What is in the three dots of the main screen, and nowhere else. */
class HomeMenu(
    val onJobs: () -> Unit = {},
    /** Null: the person does not want it to be kept. */
    val onHistory: (() -> Unit)? = {},
    val onBenchmark: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onHelp: () -> Unit = {},
)

/** It only looks like a field. A touch leads to the page with the real one. */
@Composable
internal fun HomeBar(
    onSearch: () -> Unit,
    menu: HomeMenu,
) = PillBar(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onSearch)) {
    SearchSign()
    SearchHint(stringResource(R.string.search_all), Modifier.weight(1f))
    Box(Modifier.padding(end = Space.xs)) { DotsMenu { then -> MenuLines(menu, then) } }
}

@Composable
internal fun MenuLines(
    menu: HomeMenu,
    then: (() -> Unit) -> () -> Unit = { it },
) {
    MenuLine(R.drawable.ic_checklist, R.string.jobs, then(menu.onJobs))
    menu.onHistory?.let { MenuLine(R.drawable.ic_history, R.string.history, then(it)) }
    MenuLine(R.drawable.ic_speed, R.string.benchmark, then(menu.onBenchmark))
    MenuLine(R.drawable.ic_settings, R.string.settings, then(menu.onSettings))
    MenuLine(R.drawable.ic_help, R.string.help, then(menu.onHelp))
}
