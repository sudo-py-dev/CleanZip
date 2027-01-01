package com.cleanfolder.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.cleanfolder.app.access.browse
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Question
import com.cleanfolder.app.desk.QuestionActions
import com.cleanfolder.app.desk.QuestionDialog
import com.cleanfolder.app.desk.Read
import com.cleanfolder.app.office.Pressing
import com.cleanfolder.app.pdf.PdfActions
import com.cleanfolder.app.pdf.PdfScreen
import com.cleanfolder.app.pdf.Printing
import com.cleanfolder.app.write.LinkDialog
import com.cleanfolder.app.write.isAddress

/** Connects the PDF that is open with the desk, with Android's printer and with other apps. */
@Composable
internal fun PdfPart(
    desk: Desk,
    read: Read,
    notice: Notice?,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val app = context.applicationContext as CleanFolderApp
    val reading = desk.reading
    val settings by app.settings.state.collectAsStateWithLifecycle()
    var link by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn
    SideEffect { Place.screen = "read" }
    val actions =
        PdfActions(
            onPage = reading::reached,
            onLink = { if (isAddress(it)) link = it },
            onCopy = { context.keepText(it) },
            onDark = { dark -> app.settings.change { it.copy(text = it.text.copy(hasDarkPaper = dark)) } },
            onSavePage = reading::savePicture,
            onSendPage = { page ->
                reading.lendPicture(page) { if (!context.send(listOf(it))) desk.say(Notice.NoApp) }
            },
            // Android itself could not open it without the password
            onPrint =
                activity?.takeIf { !read.isLocked }?.let {
                    {
                        val printer = it.getSystemService(PrintManager::class.java)
                        val name = read.file.name
                        val paper = read.press?.let { Pressing(name, it) } ?: Printing(read.file, read.leaves.count)
                        printer.print(name, paper, null)
                    }
                },
            onSend = { if (!context.send(listOf(read.file))) desk.say(Notice.NoApp) },
            onOpenWith = { app.openings.open(context, read.file, asks = true) },
            isSecret = desk.guarding.owns(read.file),
            onBack = reading::leave,
        )
    PdfScreen(read, settings.text.hasDarkPaper, notice, actions)
    link?.let { address ->
        LinkDialog(address, {
            link = null
            if (!context.browse(address)) desk.say(Notice.NoApp)
        }) { link = null }
    }
}

/** Asks for the password, over whatever page the person comes from. */
@Composable
internal fun LockedPdf(desk: Desk) {
    val locked by desk.reading.locked.collectAsStateWithLifecycle()
    val file = locked ?: return
    val actions =
        QuestionActions(onPassword = { password, _ -> desk.reading.unlock(password) }, onLeave = desk.reading::leave)
    QuestionDialog(Question.Password(file.wasWrong), actions)
}

internal fun Context.keepText(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
