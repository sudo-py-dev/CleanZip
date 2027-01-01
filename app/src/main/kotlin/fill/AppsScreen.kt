package com.cleanfolder.app.fill

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.files.AppUse
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.LateLoading
import com.cleanfolder.app.ui.Page

/** All apps, the biggest first. */
@Composable
fun AppsScreen(
    /** Null while they are read. */
    apps: List<AppUse>?,
    actions: AppActions,
    onBack: () -> Unit,
) = Page(stringResource(R.string.apps), onBack = onBack, isWide = true) { modifier ->
    if (apps == null) {
        Centered(modifier) { LateLoading(stringResource(R.string.reading)) }
    } else {
        LazyColumn(modifier) { apps(apps, actions) }
    }
}
