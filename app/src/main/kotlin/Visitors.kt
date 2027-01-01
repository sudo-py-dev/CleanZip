package com.cleanfolder.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.access.canUseFiles
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Coming
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.files.incoming
import com.cleanfolder.app.ui.BigIcon
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.WorkButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Brings the archive that another app opened with us to the desk. */
@Composable
internal fun TakeLink(
    desk: Desk,
    onCome: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val link by app.link.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        val uri = link ?: return@LaunchedEffect
        val new = withContext(Dispatchers.IO) { app.incoming(uri) }
        onCome()
        if (new.file != null && context.canUseFiles()) desk.show(new.file) else desk.visiting.bring(new.lent)
        app.link.compareAndSet(uri, null) // another one can be here already
    }
}

/** It is on its way. The button fills, as with every other work. */
@Composable
internal fun ComingScreen(
    coming: Coming,
    onStop: () -> Unit,
) {
    SideEffect { Place.screen = "coming" }
    BackHandler(onBack = onStop)
    Page(
        coming.name,
        bottom = {
            WorkButton(
                ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, coming.part ?: 0f, onPress = onStop),
            )
        },
    ) { modifier ->
        Centered(modifier) {
            BigIcon(R.drawable.ic_archive, isAtWork = true)
            Text(
                stringResource(R.string.fetching),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
