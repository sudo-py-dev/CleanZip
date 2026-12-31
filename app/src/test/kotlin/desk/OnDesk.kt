package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Borrowed
import com.cleanzip.app.engine.Drafts
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Mover
import com.cleanzip.app.engine.Viewed
import com.cleanzip.app.files.AppUse
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Installed
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The real engine and real files, from a tap to the end. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
abstract class OnDesk {
    @get:Rule val folder = TemporaryFolder()
    protected val phone by lazy { folder.newFolder("0") }
    protected val download by lazy { phone.resolve("Download").apply { mkdir() } }
    protected val borrowed by lazy { Borrowed(folder.root.resolve("borrowed")) }
    protected val kept = ArrayList<Pair<String, String>>()
    protected val mover by lazy { Mover(Halves(folder.root.resolve("carried"))) }

    protected val installed = SomeApps()
    protected val desk by lazy {
        download
        val archives = Archives(folder.root.resolve("inner"), freely = 10_000_000)
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val halves = Halves(folder.root.resolve("halves"))
        Desk(
            Folders(borrowed::isIn) { listOf(phone) },
            archives,
            borrowed,
            Viewed(folder.root.resolve("viewed"), archives, halves),
            halves,
            Drafts(folder.root.resolve("drafts")),
            Jobs(scope, Dispatchers.IO) { System.nanoTime() / 1_000_000 },
            scope,
            Dispatchers.IO,
            { archive, password -> kept += archive.name to password },
            installed = installed,
        ).apply { refresh() }
    }

    protected fun until(test: (DeskState) -> Boolean): DeskState =
        runBlocking {
            withTimeout(20_000) { desk.state.first(test) }
        }

    protected fun tap(file: File) = desk.tap(Item(file, Kind.of(file.name), file.length()))

    protected fun open(file: File) {
        tap(file)
        until { it.opened?.inside != null }
    }

    protected fun done() =
        desk.jobs.all.value
            .last()
            .ending as Ending.Done

    protected fun work(): DeskState {
        desk.extract()
        return until { it.fresh != null || it.notice != null || it.question != null }
    }
}

/** The apps on the phone, and if the person allowed to see their size. */
class SomeApps : Installed {
    var uses: List<AppUse>? = null // why: a test allows it later
    val apks = HashSet<String>()

    override fun has(apk: File) = apk.name in apks

    override fun sizes() = uses
}
