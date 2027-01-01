package com.cleanzip.app

import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.QuestionActions
import com.cleanzip.app.passwords.PasswordsScreen
import com.cleanzip.app.passwords.Shown
import com.cleanzip.app.passwords.hasLock
import com.cleanzip.app.passwords.rememberUnlock
import java.io.File

/** The answers to a question. The password of the open archive can be a saved one. */
@Composable
internal fun questionActions(
    desk: Desk,
    archive: File?,
): QuestionActions {
    val context = LocalContext.current
    val passwords = (context.applicationContext as CleanFolderApp).passwords
    val useSaved = rememberUnlock { archive?.let { passwords.open(it.name) }?.let { desk.answering.unlock(it) } }
    return QuestionActions(
        desk.answering::unlock,
        if (archive != null && passwords.has(archive)) useSaved else null,
        context.hasLock,
        desk.answering::allowHuge,
        { desk.jobs.stopAsking() },
        desk.answering::leaveQuestion,
    )
}

/** A password that is shown is gone as soon as the person leaves, and nobody can take a picture of it. */
@Composable
internal fun PasswordsPart(onBack: () -> Unit) {
    val passwords = (LocalContext.current.applicationContext as CleanFolderApp).passwords
    val names by passwords.names.collectAsStateWithLifecycle()
    // why: Compose keeps both in here, and never saves them
    var asked by remember { mutableStateOf<String?>(null) }
    var shown by remember { mutableStateOf<Shown?>(null) }
    val unlock = rememberUnlock { shown = asked?.let { Shown(it, passwords.open(it)) } }
    LifecycleStartEffect(Unit) { onStopOrDispose { shown = null } }
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        window?.addFlags(FLAG_SECURE)
        onDispose { window?.clearFlags(FLAG_SECURE) }
    }
    PasswordsScreen(names, shown, {
        asked = it
        if (shown?.name == it) shown = null else unlock()
    }, passwords::remove, onBack)
}
