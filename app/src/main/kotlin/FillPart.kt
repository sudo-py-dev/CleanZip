package com.cleanzip.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.files.Kind
import com.cleanzip.app.fill.AppActions
import com.cleanzip.app.fill.CleanScreen
import com.cleanzip.app.fill.FillActions
import com.cleanzip.app.fill.FillScreen

/** Connects the two pages about the room on the phone with the desk: what fills it, and what can go. */
@Composable
internal fun FillPart(
    desk: Desk,
    notice: Notice?,
    track: Track,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val filling = desk.filling
    val state by filling.state.collectAsStateWithLifecycle()
    val isCleaning = track.now == Screen.CLEAN
    LaunchedEffect(isCleaning) { filling.open(isCleaning) }
    SideEffect { Place.screen = if (isCleaning) "clean" else "fill" }
    val close = {
        // From one to the other nothing is counted anew
        track.back()
        if (!track.isOn(Screen.FILL) && !track.isOn(Screen.CLEAN)) filling.leave()
    }
    val leaveFor = {
        track.toFolders(null)
        filling.leave()
    }
    val leave = {
        // As in the folders, Back first ends the choosing
        if (filling.state.value
                ?.chosen
                .isNullOrEmpty()
        ) {
            close()
        } else {
            filling.chooseNone()
        }
    }
    BackHandler(onBack = leave)
    // Back from the page of Android where the person allows to see the apps, or where one was removed
    val isAway = remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (isAway.value) filling.again()
        isAway.value = false
        onPauseOrDispose {}
    }
    val forApps = appActions(desk) { isAway.value = true }
    val cache = rememberLauncherForActivityResult(StartActivityForResult()) { desk.clearing.end() }
    val clearCache =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            {
                desk.clearing.begin()
                try {
                    cache.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE))
                } catch (_: ActivityNotFoundException) {
                    desk.say(Notice.NoApp)
                }
            }
        } else {
            null
        }
    val filled = state ?: return
    val actions =
        FillActions(
            onTurn = filling::turn,
            onTick = filling::tick,
            onTickAll = filling::tickAll,
            onLook = {
                when (it.kind) {
                    Kind.ARCHIVE -> desk.show(it.file).also { leaveFor() }
                    Kind.FOLDER -> desk.go(it.file).also { leaveFor() }
                    else -> app.open(context, it, filled.items, canChange = true)
                }
            },
            onStorage = filling::show,
            onBin = { track.go(Screen.BIN) },
            onDelete = filling::delete,
            onAgain = { filling.show(filled.fill.storage) },
            onCache = clearCache,
            onEmptyBin = { desk.binning.empty(filled.fill.storage, filling::again) },
            forApps = forApps,
            onOther = { track.go(if (isCleaning) Screen.FILL else Screen.CLEAN) },
            onBack = leave,
        )
    // The count begins in a moment, and then it is about this page
    if (filled.isCleaning != isCleaning) return
    if (isCleaning) CleanScreen(filled, notice, actions) else FillScreen(filled, notice, actions)
}

/** What can be done with an app is done by Android. */
@Composable
internal fun appActions(
    desk: Desk,
    onLeft: () -> Unit = {},
): AppActions {
    val context = LocalContext.current
    val go = { action: String, id: String? ->
        val intent = Intent(action, id?.let { "package:$it".toUri() })
        if (context.canStart(intent)) onLeft() else desk.say(Notice.NoApp)
    }
    return AppActions(
        onApp = { go(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, it) },
        onRemove = { go(Intent.ACTION_DELETE, it) },
        onAllow = { go(Settings.ACTION_USAGE_ACCESS_SETTINGS, null) },
    )
}

private fun Context.canStart(intent: Intent) =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
