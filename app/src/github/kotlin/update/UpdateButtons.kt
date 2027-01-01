package com.cleanfolder.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.Beside
import com.cleanfolder.app.ui.MainButton
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.SmoothBar
import com.cleanfolder.app.ui.gliding
import com.cleanfolder.app.ui.theme.Space
import kotlin.math.roundToInt

/** What can be done in each state of the sheet. */
@Composable
internal fun Buttons(
    getting: Getting?,
    actions: UpdateActions,
) = when (getting) {
    null -> {
        MainButton(R.drawable.ic_download, stringResource(R.string.update_now), actions.onUpdate)
        Answers(R.string.ignore to actions.onIgnore, R.string.later to actions.onLater)
    }
    Getting.NotAllowed -> {
        MainButton(R.drawable.ic_arrow_outward, stringResource(R.string.update_open_switch), actions.onAllow)
        QuietButton(stringResource(R.string.cancel), actions.onStop)
    }
    is Getting.Loading -> {
        Loading(getting.percent)
        QuietButton(stringResource(R.string.stop), actions.onStop)
    }
    Getting.Asking -> {
        MainButton(R.drawable.ic_mobile_arrow_down, stringResource(R.string.update_show_again), actions.onQuestion)
        QuietButton(stringResource(R.string.cancel), actions.onStop)
    }
    Getting.Failed -> {
        MainButton(R.drawable.ic_refresh, stringResource(R.string.try_again), actions.onUpdate)
        Answers(R.string.cancel to actions.onStop, R.string.update_browser to actions.onBrowser)
    }
}

/** Two quiet answers in even halves, below the main one. */
@Composable
private fun Answers(
    first: Pair<Int, () -> Unit>,
    second: Pair<Int, () -> Unit>,
) = Beside(
    { Box(it, Alignment.Center) { QuietButton(stringResource(first.first), first.second) } },
    { Box(it, Alignment.Center) { QuietButton(stringResource(second.first), second.second) } },
)

@Composable
private fun Loading(percent: Int) {
    val shown by gliding(percent.toFloat())
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(stringResource(R.string.update_loading), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.percent, shown.roundToInt()),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    SmoothBar(percent / 100f, Modifier.height(Space.s))
}
