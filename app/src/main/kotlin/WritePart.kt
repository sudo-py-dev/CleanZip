package com.cleanzip.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.browse
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Goal
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Written
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.ui.wayText
import com.cleanzip.app.write.DoubtActions
import com.cleanzip.app.write.DoubtDialog
import com.cleanzip.app.write.LinkDialog
import com.cleanzip.app.write.WriteActions
import com.cleanzip.app.write.WriteScreen
import com.cleanzip.app.write.isAddress

/** Connects the text that is open with the desk and with other apps. */
@Composable
internal fun WritePart(
    desk: Desk,
    written: Written,
    notice: Notice?,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val writing = desk.writing
    val settings by app.settings.state.collectAsStateWithLifecycle()
    var link by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn
    SideEffect { Place.screen = "write" }
    // The app can end while another one is in front
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { writing.keep() }
    val actions =
        WriteActions(
            onTouched = writing::touched,
            onSave = writing::save,
            onTurn = writing::turn,
            onCopy = writing::copy,
            onSend = { if (!context.send(listOf(written.file))) desk.say(Notice.NoApp) },
            onOpenWith = { app.openings.open(context, written.file, asks = true) },
            onLook = { look -> app.settings.change { it.copy(text = look) } },
            onLink = { if (isAddress(it)) link = it },
            onTooMuch = { desk.say(Notice.TooMuch) },
            onBack = writing::back,
        )
    WriteScreen(written, placeOf(written.goal), settings.text, notice, actions)
    written.doubt?.let {
        DoubtDialog(written, it, DoubtActions(writing::go, writing::copy, writing::giveUp, writing::stay))
    }
    link?.let { address ->
        LinkDialog(address, {
            link = null
            if (!context.browse(address)) desk.say(Notice.NoApp)
        }) { link = null }
    }
}

/** /Phone/Download/Trip.zip/notes.txt */
@Composable
private fun placeOf(goal: Goal): String {
    val (folder, steps) =
        when (goal) {
            is Goal.OnPhone -> goal.file.parentFile to listOf(goal.name)
            is Goal.InArchive -> goal.archive.parentFile to listOf(goal.archive.name) + goal.way.split('/')
        }
    val folders = (LocalContext.current.applicationContext as CleanFolderApp).folders
    // The place of a lent archive is only a sentence
    return if (folders.isGuest(folder)) wayText(steps) else wayTo(folder).path + wayText(steps)
}
