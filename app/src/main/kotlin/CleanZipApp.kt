package com.cleanzip.app

import android.app.Application
import android.os.SystemClock
import com.cleanzip.app.crash.CrashActivity
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.Worker
import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.storages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.io.File

/** What lives as long as the app. */
class CleanZipApp : Application() {
    private val scope = MainScope()
    private val archives by lazy { Archives(cacheDir.resolve("inner")) }
    private val halves by lazy { Halves(filesDir.resolve("halves")) }

    val folders by lazy { Folders(::storages) }

    val desk by lazy {
        val worker = Worker(archives, halves, Dispatchers.IO, SystemClock::elapsedRealtime)
        Desk(folders, archives, worker, scope, Dispatchers.IO)
    }

    override fun onCreate() {
        super.onCreate()
        // The screen after a crash has a process of its own, and must not watch itself
        if (":crash" in File("/proc/self/cmdline").readText()) return
        CrashActivity.watch(this)
        scope.launch(Dispatchers.IO) { archives.forgetAll() }
    }
}
