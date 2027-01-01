package com.cleanfolder.app.update

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.settings.REPOSITORY
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.SwitchRow
import com.cleanfolder.app.ui.dateText
import com.cleanfolder.app.ui.together
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

/** Always a file of our own page. The page and the file keep the first name of the app, or older versions find no update. */
val Release.download get() = "$REPOSITORY/releases/download/v$version/CleanFolder.apk"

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
        stringResource(R.string.update_each_day, timeText()),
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
            value =
                listOfNotNull(
                    about?.let { stringResource(it) },
                    lastText(state),
                ).joinToString("\n").ifEmpty { null },
            control = {}, // it opens nothing, the answer comes right here
            onClick = onLook,
        )
    }
}

/** 10:00 AM, or 10:00, as the person chose in Android. */
@Composable
private fun timeText(): String {
    val context = LocalContext.current
    val today = LocalDate.now().atTime(lookTime).atZone(ZoneId.systemDefault())
    return together(DateFormat.getTimeFormat(context).format(Date.from(today.toInstant())))
}

@Composable
private fun lastText(state: UpdateState): String? {
    val date = dateText(state.last)
    return if (date.isEmpty() || state.answer == Answer.LOOKING) null else stringResource(R.string.update_last, date)
}
