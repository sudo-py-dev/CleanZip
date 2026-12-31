package com.cleanzip.app

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.access.asksInSettings
import com.cleanzip.app.access.canUseFiles
import com.cleanzip.app.access.openAccessPage
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.opening.LocalFaces

/** Connects the screens with the app and with Android. */
@Composable
fun AppRoot(desk: Desk) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    var isAllowed by remember { mutableStateOf(context.canUseFiles()) } // why: Android does not tell when it changes
    LifecycleResumeEffect(Unit) {
        isAllowed = context.canUseFiles()
        app.faces.lookAgain() // an app can be new, or gone
        if (isAllowed) desk.refresh()
        onPauseOrDispose { }
    }
    val link by app.link.collectAsStateWithLifecycle()
    val state by desk.state.collectAsStateWithLifecycle()
    // One archive from another app needs no access: Android 11 and newer let every app put new files in Download
    val isGuest = state.isGuest || (link != null && asksInSettings)
    if (isAllowed ||
        isGuest
    ) {
        CompositionLocalProvider(LocalFaces provides app.faces) { Screens(desk) }
    } else {
        Access(state.notice, { app.link.value = it }) {
            isAllowed =
                context.canUseFiles().also { if (it) desk.refresh() }
        }
    }
}

@Composable
private fun Access(
    notice: Notice?,
    onLink: (Uri) -> Unit,
    onAnswer: () -> Unit,
) {
    val context = LocalContext.current
    var hasNoPage by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    val question =
        rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
            // After two times No Android never asks again, and only the settings are left
            if (answers.values.any { !it }) hasNoPage = !context.openAccessPage()
            onAnswer()
        }
    val one = rememberLauncherForActivityResult(OpenDocument()) { if (it != null) onLink(it) }
    SideEffect { Place.screen = "access" }
    val allow = {
        if (asksInSettings) {
            hasNoPage = !context.openAccessPage()
        } else {
            question.launch(arrayOf(READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE))
        }
    }
    AccessScreen(hasNoPage, allow, notice, if (asksInSettings) ({ one.launch(arrayOf("*/*")) }) else null)
}
