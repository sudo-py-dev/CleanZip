package com.cleanfolder.app.crash

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cleanfolder.app.MainActivity
import com.cleanfolder.app.settings.SettingsStore
import com.cleanfolder.app.settings.inChosenLanguage
import com.cleanfolder.app.ui.theme.AppTheme

private const val REPORT = "report"
private const val NEW_START = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

/**
 * Shown after a crash. It has a process of its own, because the one of the app is gone. There nothing watches for
 * crashes, so it can never open itself again and again.
 */
class CrashActivity : ComponentActivity() {
    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.inChosenLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val report = intent.getStringExtra(REPORT).orEmpty()
        val theme = SettingsStore(this).state.value.appearance
        setContent {
            AppTheme(theme) {
                CrashScreen(
                    report,
                    onOpen = ::openAgain,
                    onCopy = { copyReport(report) },
                    onReport = { openForm(report) },
                )
            }
        }
    }

    private fun openAgain() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(NEW_START))
        finish()
    }

    companion object {
        /** From now on a crash opens this screen. Then Android ends the app as always. */
        fun watch(context: Context) {
            val android = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val report = crashReport(error, Place.screen)
                    Crashes(context).keep(report)
                    val screen = Intent(context, CrashActivity::class.java).addFlags(NEW_START)
                    context.startActivity(screen.putExtra(REPORT, report))
                } catch (_: Throwable) {
                    // why: whatever goes wrong here, Android must still get the first error
                } finally {
                    android?.uncaughtException(thread, error)
                }
            }
        }
    }
}
