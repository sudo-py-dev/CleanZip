package com.cleanfolder.app.passwords

import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/** As long as this is there, nobody can take a picture of the screen, and the list of open apps shows nothing of it. */
@Composable
internal fun NoPictures() {
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        window?.addFlags(FLAG_SECURE)
        onDispose { window?.clearFlags(FLAG_SECURE) }
    }
}
