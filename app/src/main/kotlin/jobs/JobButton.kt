package com.cleanfolder.app.jobs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.ControlShape
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** The work that runs: the button of it fills, and Stop stands beside it. A touch on it shows all jobs. */
@Composable
fun JobButton(
    job: Job,
    /** How many come after it. */
    waiting: Int,
    onOpen: () -> Unit,
    onStop: () -> Unit,
) = Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(Space.s)) {
    val more = if (waiting > 0) pluralStringResource(R.plurals.more_waiting, waiting, waiting) else null
    val far = if (job.asks != null) stringResource(R.string.needs_answer) else howFar(job.work)
    val about = listOfNotNull(far, more).joinToString(" \u00B7 ")
    val part = if (job.work.isWaiting) 0f else job.work.part
    WorkButton(ButtonJob(titleOf(job), job.kind.icon, part, about = about, onPress = onOpen), Modifier.weight(1f))
    FilledTonalIconButton(onStop, Modifier.width(Size.mainButton).fillMaxHeight(), shape = ControlShape) {
        Icon(painterResource(R.drawable.ic_stop), stringResource(R.string.stop))
    }
}
