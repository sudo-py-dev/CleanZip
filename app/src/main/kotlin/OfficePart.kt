package com.cleanzip.app

import android.print.PrintManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.browse
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Study
import com.cleanzip.app.office.OfficeActions
import com.cleanzip.app.office.OfficeScreen
import com.cleanzip.app.office.Pressing
import com.cleanzip.app.write.LinkDialog

/** Connects the Word or Excel file that is open with the desk, with Android's printer and with other apps. */
@Composable
internal fun OfficePart(
    desk: Desk,
    study: Study,
    notice: Notice?,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val app = context.applicationContext as CleanFolderApp
    val settings by app.settings.state.collectAsStateWithLifecycle()
    var link by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn
    SideEffect { Place.screen = "study" }
    val actions =
        OfficeActions(
            onPlace = desk.studying::reached,
            onLink = { link = it },
            onCopy = { context.keepText(it) },
            onDark = { dark -> app.settings.change { it.copy(text = it.text.copy(hasDarkPaper = dark)) } },
            onNear = { near -> app.settings.change { it.copy(text = it.text.copy(near = near)) } },
            onPrint =
                activity?.let {
                    { press ->
                        val name = study.file.name
                        it.getSystemService(PrintManager::class.java).print(name, Pressing(name, press), null)
                    }
                },
            onSend = { if (!context.send(listOf(study.file))) desk.say(Notice.NoApp) },
            onOpenWith = { app.openings.open(context, study.file, asks = true) },
            isSecret = desk.guarding.owns(study.file),
            onBack = desk.studying::leave,
        )
    OfficeScreen(study, settings.text, notice, actions)
    link?.let { address ->
        LinkDialog(address, {
            link = null
            if (!context.browse(address)) desk.say(Notice.NoApp)
        }) { link = null }
    }
}
