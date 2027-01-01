package com.cleanfolder.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.theme.Size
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
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Box(Modifier.fillMaxWidth().windowInsetsPadding(top), Alignment.TopCenter) {
        Surface(
            onSearch,
            Modifier.widthIn(max = Size.contentMax).padding(Space.l, Space.s).fillMaxWidth(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                Modifier.heightIn(min = Size.touchMin).padding(start = Space.l),
                Arrangement.spacedBy(Space.m),
                Alignment.CenterVertically,
            ) {
                val quiet = MaterialTheme.colorScheme.onSurfaceVariant
                PlainIcon(R.drawable.ic_search, quiet)
                Text(
                    stringResource(R.string.search_all),
                    Modifier.weight(1f),
                    quiet,
                    style = MaterialTheme.typography.bodyLarge,
                )
                DotsMenu { then -> MenuLines(menu, then) }
            }
        }
    }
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
