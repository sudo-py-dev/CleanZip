package com.cleanfolder.app

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.SafeLine
import com.cleanfolder.app.desk.canBeShown
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.office.OfficeFiles
import com.cleanfolder.app.passwords.NoPictures
import java.io.File

/** Locks the safe folder as soon as the person is somewhere else, also in another app. */
@Composable
internal fun SafeKeeper(
    desk: Desk,
    state: DeskState,
    screen: Screen,
) {
    val isThere = screen == Screen.SAFE
    if (isThere) NoPictures()
    // While files are chosen for it, it stays open behind them
    LaunchedEffect(isThere, state.isHiding) { if (!isThere && !state.isHiding) desk.guarding.leave() }
    val activity = LocalActivity.current
    LifecycleStartEffect(Unit) {
        onStopOrDispose { if (activity?.isChangingConfigurations != true) desk.guarding.lock() }
    }
}

/** Only what this app shows itself. Another app could keep what it gets. */
internal fun Desk.look(line: SafeLine) {
    if (line.kind in unseen) return say(Notice.TakeOutFirst)
    val other = { say(Notice.TakeOutFirst) }
    guarding.walking.view(line) { file: File ->
        when {
            line.kind.canBeShown -> showing.openAlone(file)
            line.kind == Kind.PDF -> reading.open(file, onNoPdf = other)
            OfficeFiles.knows(line.name) -> studying.open(file, other)
            else -> writing.open(file, isFixed = true, onNoText = other)
        }
    }
}

private val unseen = setOf(Kind.ARCHIVE, Kind.APP, Kind.MUSIC, Kind.BOOK)
