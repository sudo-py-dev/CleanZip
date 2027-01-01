package com.cleanfolder.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.opening.OpenActions
import com.cleanfolder.app.opening.OpenSheet
import com.cleanfolder.app.opening.OpenerApp
import com.cleanfolder.app.opening.OpenersScreen
import com.cleanfolder.app.opening.Remembered
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** In Settings: which app always opens which files. */
@Composable
internal fun OpenersPart(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val openings = app.openings
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val asked by openings.asked.collectAsStateWithLifecycle()
    val all by produceState<List<Remembered>?>(null, settings.openers) {
        value = withContext(Dispatchers.IO) { openings.remembered(settings.openers) }
    }
    OpenersScreen(all, openings::change, openings::forget, onBack)
    asked?.let { now ->
        val pick = { it: OpenerApp, isAlways: Boolean -> openings.choose(context, now, it, isAlways) }
        OpenSheet(now, OpenActions(pick, onClose = openings::leave))
    }
}
