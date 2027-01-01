package com.cleanfolder.app

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import com.cleanfolder.app.crash.CrashActivity
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.Jobs
import com.cleanfolder.app.desk.Traces
import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Halves
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.PhoneInstalled
import com.cleanfolder.app.files.storages
import com.cleanfolder.app.jobs.keepAlive
import com.cleanfolder.app.opening.PhoneApps
import com.cleanfolder.app.opening.PhoneFaces
import com.cleanfolder.app.passwords.Passwords
import com.cleanfolder.app.passwords.PhoneFinger
import com.cleanfolder.app.quick.Jump
import com.cleanfolder.app.settings.History
import com.cleanfolder.app.settings.SavedHome
import com.cleanfolder.app.settings.SavedMarks
import com.cleanfolder.app.settings.SavedSpeed
import com.cleanfolder.app.settings.SavedTray
import com.cleanfolder.app.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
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

    val faces by lazy { PhoneFaces(this) }

    val openings by lazy { Openings(apps, settings, { desk }, scope) }
    private val halves by lazy { Halves(filesDir.resolve("halves")) }

    private val drafts by lazy { Drafts(filesDir.resolve("drafts")) }

    /** An archive from another app. Null: it was taken already. */
    val link = MutableStateFlow<Uri?>(null)

    val folders by lazy { Folders(borrowed::isIn, { settings.state.value.listing.look }, ::storages) }

    val history by lazy { History(getSharedPreferences("history", MODE_PRIVATE)) }

    private val marks by lazy {
        SavedMarks(getSharedPreferences("marks", MODE_PRIVATE)) { settings.state.value.listing.hasHistory }
    }

    fun forgetHistory() = history.clear().also { marks.clear() }

    private val lastSpeed by lazy { SavedSpeed(getSharedPreferences("benchmark", MODE_PRIVATE)) }

    private val traces =
        Traces { if (settings.state.value.listing.hasHistory) history.add(it) }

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
            SavedHome(getSharedPreferences("home", MODE_PRIVATE)),
            PhoneInstalled(this),
            marks = marks,
            finger = PhoneFinger(getSharedPreferences("finger", MODE_PRIVATE), this),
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
            viewed.forgetSecrets()
            drafts.clean()
        }
    }
}
