package com.cleanzip.app

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.access.asksInSettings
import com.cleanzip.app.access.canUseFiles
import com.cleanzip.app.access.openAccessPage
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk

/** Connects the screens with the app and with Android. */
@Composable
fun AppRoot(desk: Desk) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.canUseFiles()) } // why: Android does not tell when it changes
    LifecycleResumeEffect(Unit) {
        isAllowed = context.canUseFiles()
        if (isAllowed) desk.refresh()
        onPauseOrDispose { }
    }
    if (isAllowed) Screens(desk) else Access { isAllowed = context.canUseFiles().also { if (it) desk.refresh() } }
}

@Composable
private fun Access(onAnswer: () -> Unit) {
    val context = LocalContext.current
    var hasNoPage by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    val question =
        rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
            // After two times No Android never asks again, and only the settings are left
            if (answers.values.any { !it }) hasNoPage = !context.openAccessPage()
            onAnswer()
        }
    SideEffect { Place.screen = "access" }
    AccessScreen(hasNoPage) {
        if (asksInSettings) {
            hasNoPage = !context.openAccessPage()
        } else {
            question.launch(arrayOf(READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE))
        }
    }
}
