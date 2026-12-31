package com.cleanzip.app

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import com.cleanzip.app.crash.CrashActivity
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Jobs
import com.cleanzip.app.desk.Traces
import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Borrowed
import com.cleanzip.app.engine.Drafts
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Viewed
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.PhoneInstalled
import com.cleanzip.app.files.storages
import com.cleanzip.app.jobs.keepAlive
import com.cleanzip.app.opening.PhoneApps
import com.cleanzip.app.opening.PhoneFaces
import com.cleanzip.app.passwords.Passwords
import com.cleanzip.app.quick.Jump
import com.cleanzip.app.settings.FirstFolder
import com.cleanzip.app.settings.History
import com.cleanzip.app.settings.SavedMarks
import com.cleanzip.app.settings.SavedSpeed
import com.cleanzip.app.settings.SavedTray
import com.cleanzip.app.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/** What lives as long as the app. */
class CleanFolderApp : Application() {
    val scope = MainScope()

    /** Where a long press on the icon or a notification leads. Null: it was followed already. */
    val jump = MutableStateFlow<Jump?>(null)

    val settings by lazy { SettingsStore(this) }

    val passwords by lazy { Passwords(getSharedPreferences("passwords", MODE_PRIVATE)) }

    private val archives by lazy { Archives(cacheDir.resolve("inner")) }
    private val borrowed by lazy { Borrowed(cacheDir.resolve("borrowed")) }
    private val viewed by lazy { Viewed(cacheDir.resolve("viewed"), archives, halves) }
    private val apps by lazy { PhoneApps(this) }

    val faces by lazy { PhoneFaces(this, apps, { settings.state.value.openers }) }

    val openings by lazy {
        scope.launch {
            val chosen = settings.state.map { it.openers }.distinctUntilChanged()
            chosen.drop(1).collect { faces.lookAgain() }
        }
        Openings(apps, settings, { desk }, scope)
    }
    private val halves by lazy { Halves(filesDir.resolve("halves")) }

    private val drafts by lazy { Drafts(filesDir.resolve("drafts")) }

    /** An archive from another app. Null: it was taken already. */
    val link = MutableStateFlow<Uri?>(null)

    val folders by lazy { Folders(borrowed::isIn, { settings.state.value.listing.look }, ::firstFolder, ::storages) }

    val history by lazy { History(getSharedPreferences("history", MODE_PRIVATE)) }

    private val marks by lazy {
        SavedMarks(getSharedPreferences("marks", MODE_PRIVATE)) { settings.state.value.listing.hasHistory }
    }

    fun forgetHistory() = history.clear().also { marks.clear() }

    private val lastSpeed by lazy { SavedSpeed(getSharedPreferences("benchmark", MODE_PRIVATE)) }

    private fun firstFolder(): File? =
        when (settings.state.value.listing.first) {
            FirstFolder.PHONE -> storages().firstOrNull()
            FirstFolder.DOWNLOAD -> null
            FirstFolder.LAST -> history.last
        }

    private val traces =
        Traces({ history.last = it }) { if (settings.state.value.listing.hasHistory) history.add(it) }

    val desk by lazy {
        val jobs = Jobs(scope, Dispatchers.IO, SystemClock::elapsedRealtime)
        keepAlive(jobs, scope)
        Desk(
            folders,
            archives,
            borrowed,
            viewed,
            halves,
            drafts,
            jobs,
            scope,
            Dispatchers.IO,
            passwords::keep,
            traces,
            lastSpeed,
            SavedTray(getSharedPreferences("tray", MODE_PRIVATE)),
            PhoneInstalled(this),
            marks = marks,
        )
    }

    override fun onCreate() {
        super.onCreate()
        // The screen after a crash has a process of its own, and must not watch itself
        if (":crash" in File("/proc/self/cmdline").readText()) return
        CrashActivity.watch(this)
        scope.launch(Dispatchers.IO) {
            archives.forgetAll()
            borrowed.clean()
            viewed.clean()
            drafts.clean()
        }
    }
}
