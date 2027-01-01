package com.cleanfolder.app.desk

import com.cleanfolder.app.files.AppUse
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Installed
import com.cleanfolder.app.files.Sight
import com.cleanfolder.app.files.fillOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as Coroutine

/** What the main screen shows. */
data class Home(
    /** Null: nobody counted yet. */
    val sight: Sight? = null,
    /** What can go without a second thought. */
    val free: Long = 0,
    val apps: Int = 0,
    /** All of them together. Null: the person did not allow to see it. */
    val appSize: Long? = null,
)

/** Keeps it for the next start, so the screen is full at once. */
interface KeptHome {
    var home: Home? // why: it is the store itself
}

internal object NoHome : KeptHome {
    override var home: Home? // why: the store asks for it
        get() = null
        set(_) = Unit
}

/** Counts the phone and its card for the main screen. */
class Homing internal constructor(
    private val folders: Folders,
    private val filling: Filling,
    private val installed: Installed,
    private val kept: KeptHome,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    private val now = MutableStateFlow(Home())
    val state: StateFlow<Home> = now.asStateFlow()
    private val all = MutableStateFlow<List<AppUse>?>(null)

    /** Null while they are read for the first time. */
    val apps: StateFlow<List<AppUse>?> = all.asStateFlow()

    private var counting: Coroutine? = null // why: one count at a time is enough

    /** The person is on the main screen, or is there again. */
    fun look() {
        if (counting?.isActive == true) return
        counting =
            scope.launch(io) {
                if (now.value.sight == null) kept.home?.let { now.value = it }
                now.update { it.present() }
                count(this)
            }
    }

    private fun count(here: CoroutineScope) {
        val fills = folders.storages().map { fillOf(it, { !here.isActive }) ?: return }
        val main = fills.firstOrNull() ?: return
        val filled = filling.keep(main)
        val apps = filled.apps ?: installed.apps()
        val sight = fills.map { it.sight }.reduce(Sight::plus)
        val home = Home(sight, filled.free, apps.size, filled.apps?.sumOf { it.size ?: 0 })
        kept.home = home
        now.value = home
    }

    /** What was deleted meanwhile is not shown until the count is over. */
    private fun Home.present() =
        copy(sight = sight?.let { all -> all.copy(recent = all.recent.filter { it.file.exists() }) })

    /** For the page of the apps. One of them can be gone since the last look. */
    fun readApps() {
        scope.launch(io) { all.value = installed.apps() }
    }
}
