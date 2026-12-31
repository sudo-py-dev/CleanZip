package com.cleanzip.app.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.settings.REPOSITORY
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.SwitchRow

/** Always a file of our own page. */
val Release.download get() = "$REPOSITORY/releases/download/v$version/CleanZip.apk"

/** The first rows of "Support" in Settings. */
@Composable
fun UpdateRows(
    state: UpdateState,
    onTurn: (Boolean) -> Unit,
    onLook: () -> Unit,
    onOpen: () -> Unit,
) {
    SwitchRow(
        R.drawable.ic_sync,
        stringResource(R.string.update_by_itself),
        stringResource(R.string.update_by_itself_about),
        state.isOn,
        onTurn,
    )
    val newer = state.newer
    if (newer != null) {
        val title = stringResource(R.string.update_title, newer.version)
        PressRow(R.drawable.ic_download, title, value = stringResource(R.string.update_now), onClick = onOpen)
    } else {
        val about =
            when (state.answer) {
                Answer.NONE -> null
                Answer.LOOKING -> R.string.update_looking
                Answer.NEWEST -> R.string.update_newest
                Answer.FAILED -> R.string.update_failed
            }
        PressRow(
            R.drawable.ic_refresh,
            stringResource(R.string.update_look),
            value = about?.let { stringResource(it) },
            control = {}, // it opens nothing, the answer comes right here
            onClick = onLook,
        )
    }
}
