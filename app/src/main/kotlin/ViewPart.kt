package com.cleanfolder.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Shown
import com.cleanfolder.app.desk.canBeShown
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.TextKind
import com.cleanfolder.app.office.OfficeFiles
import com.cleanfolder.app.opening.endingOf
import com.cleanfolder.app.tools.RenameDialog
import com.cleanfolder.app.view.ViewActions
import com.cleanfolder.app.view.ViewScreen
import java.io.File

/** What is out of the safe folder goes to no other app. */
internal fun (() -> Unit).unlessSecret(isSecret: Boolean) = takeUnless { isSecret }

/** Photos, videos, texts, PDF files and those of an office open here, unless the person chose an app for them. */
internal fun CleanFolderApp.isOurs(file: File) =
    (
        Kind.of(file.name).let { it.canBeShown || it == Kind.PDF } ||
            TextKind.of(file.name) != null ||
            OfficeFiles.knows(file.name)
    ) &&
        endingOf(file.name) !in settings.state.value.openers

internal fun CleanFolderApp.open(
    context: Context,
    item: Item,
    among: List<Item>,
    canChange: Boolean,
) = when {
    !isOurs(item.file) -> openings.open(context, item.file)
    item.kind.canBeShown -> desk.showing.open(item.file, among, canChange)
    item.kind == Kind.PDF -> openings.read(context, item.file)
    OfficeFiles.knows(item.file.name) -> openings.study(context, item.file)
    else -> openings.write(context, item.file)
}

/** Connects the big view with the desk and with other apps. */
@Composable
internal fun ViewPart(
    desk: Desk,
    shown: Shown,
    notice: Notice?,
    /** It is in the tray now, and wants a folder. */
    onTaken: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val showing = desk.showing
    var isNaming by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it over a turn
    SideEffect { Place.screen = "view" }
    BackHandler(onBack = showing::leave)
    val take = { isMove: Boolean ->
        showing.take(isMove)
        desk.finding.leave()
        desk.filling.leave()
        onTaken()
    }
    val isSecret = desk.guarding.owns(shown.item.file)
    val actions =
        ViewActions(
            onTurn = showing::turnTo,
            onSend =
                { if (!context.send(listOf(shown.item.file))) desk.say(Notice.NoApp) }.unlessSecret(isSecret),
            onRename = { isNaming = true },
            onMove = { take(true) },
            onCopy = { take(false) },
            onDelete = showing::delete,
            onOpenWith = { app.openings.open(context, shown.item.file, asks = true) }.unlessSecret(isSecret),
            onBack = showing::leave,
        )
    ViewScreen(shown, notice, actions)
    if (isNaming) RenameDialog(shown.item.file, showing::rename) { isNaming = false }
}
