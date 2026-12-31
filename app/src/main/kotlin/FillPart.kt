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
    val close = {
        filling.leave()
        onBack()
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
    // Back from the page of Android where the person allows to see the apps, or where a cache was cleared
    val isAway = remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (isAway.value) filling.again()
        isAway.value = false
        onPauseOrDispose {}
    }
    val leaveTo = { intent: Intent ->
        isAway.value = context.canStart(intent)
        if (!isAway.value) desk.say(Notice.NoApp)
    }
    val cache = rememberLauncherForActivityResult(StartActivityForResult()) { filling.cleared() }
    val clearCache =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            {
                filling.clearing()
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
                    Kind.ARCHIVE -> desk.show(it.file).also { close() }
                    Kind.FOLDER -> desk.go(it.file).also { close() }
                    else -> app.open(context, it, filled.items, canChange = true)
                }
            },
            onStorage = filling::show,
            onBin = onBin,
            onDelete = filling::delete,
            onAgain = { filling.show(filled.fill.storage) },
            onCache = clearCache,
            onEmptyBin = { desk.binning.empty(filled.fill.storage, filling::again) },
            onAllowApps = { leaveTo(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
            onApp = { leaveTo(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$it".toUri())) },
            onBack = leave,
        )
    FillScreen(filled, notice, actions)
}

private fun Context.canStart(intent: Intent) =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
