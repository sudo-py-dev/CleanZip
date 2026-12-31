package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.canUseFiles
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Coming
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.files.incoming
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.theme.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Brings the archive that another app opened with us to the desk. */
@Composable
internal fun TakeLink(
    desk: Desk,
    onCome: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanZipApp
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
            Icon(
                painterResource(R.drawable.ic_archive),
                null,
                Modifier.size(Size.logo),
                MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.fetching),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
