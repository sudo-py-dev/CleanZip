package com.cleanzip.app.folders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowsCard
import com.cleanzip.app.ui.Sheet
import com.cleanzip.app.ui.theme.Space

class MoreActions(
    val onJobs: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

/** What is needed less often than the one button. */
@Composable
fun MoreSheet(
    actions: MoreActions,
    onClose: () -> Unit,
) = Sheet(onClose) {
    val then = { act: () -> Unit ->
        {
            onClose()
            act()
        }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        RowsCard {
            PressRow(R.drawable.ic_checklist, stringResource(R.string.jobs), onClick = then(actions.onJobs))
            PressRow(R.drawable.ic_settings, stringResource(R.string.settings), onClick = then(actions.onSettings))
        }
    }
}
