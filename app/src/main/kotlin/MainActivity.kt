package com.cleanfolder.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.files.linkIn
import com.cleanfolder.app.quick.jumpFrom
import com.cleanfolder.app.quick.showJumps
import com.cleanfolder.app.settings.inChosenLanguage
import com.cleanfolder.app.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as CleanFolderApp

    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.inChosenLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        showJumps(this, MainActivity::class, Jumps.all)
        if (savedInstanceState == null) jump(intent)
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            AppTheme(settings.appearance) { AppRoot(app.desk) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        jump(intent)
    }

    private fun jump(intent: Intent) {
        linkIn(intent)?.let { app.link.value = it }
        Jumps.all.jumpFrom(intent)?.let {
            app.jump.value = it
            ShortcutManagerCompat.reportShortcutUsed(this, it.id) // the most used can stand first
        }
    }
}
