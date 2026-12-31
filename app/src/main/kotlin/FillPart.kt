package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.files.Kind
import com.cleanzip.app.fill.FillActions
import com.cleanzip.app.fill.FillScreen

/** Connects the page of what fills the phone with the desk. */
@Composable
internal fun FillPart(
    desk: Desk,
    notice: Notice?,
    onBin: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val filling = desk.filling
    val state by filling.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { filling.open() }
    SideEffect { Place.screen = "fill" }
    val leave = {
        // As in the folders, Back first ends the choosing
        if (filling.state.value
                ?.chosen
                .isNullOrEmpty()
        ) {
            filling.leave()
            onBack()
        } else {
            filling.chooseNone()
        }
    }
    BackHandler(onBack = leave)
    val filled = state ?: return
    val actions =
        FillActions(
            onTurn = filling::turn,
            onTick = filling::tick,
            onTickDoubles = filling::tickDoubles,
            onLook = {
                if (it.kind == Kind.ARCHIVE) {
                    desk.show(it.file)
                    leave()
                } else {
                    app.open(context, it, filled.items, canChange = true)
                }
            },
            onStorage = filling::show,
            onBin = onBin,
            onDelete = filling::delete,
            onAgain = { filling.show(filled.fill.storage) },
            onBack = leave,
        )
    FillScreen(filled, notice, actions)
}
