package com.cleanfolder.app

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

/** With the first job, and only once: may the work be shown outside of the app? It runs with a No too. */
@Composable
internal fun rememberNoteQuestion(): () -> Unit {
    val context = LocalContext.current
    val question = rememberLauncherForActivityResult(RequestPermission()) { }
    return {
        val asked = context.getSharedPreferences("asked", Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked.getBoolean("notes", false)) {
            asked.edit { putBoolean("notes", true) }
            question.launch(POST_NOTIFICATIONS)
        }
    }
}
