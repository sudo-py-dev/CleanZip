package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Halves
import com.cleanfolder.app.engine.Mover
import com.cleanfolder.app.engine.Safe
import com.cleanfolder.app.engine.SafeKey
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.AppUse
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Installed
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.passwords.Finger
import com.cleanfolder.app.pdf.FakePdf
import com.cleanfolder.app.pdf.Pdf
import com.cleanfolder.app.pdf.PdfLocked
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import javax.crypto.Cipher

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

    /** "locked" in a file means that it has the password "open". Each line is a page. */
    private fun pdfOf(
        file: File,
        password: String?,
    ): Pdf {
        val lines = file.readLines()
        if (lines.first() == "locked" && password != "open") throw PdfLocked()
        if (lines.first() == "broken") throw IOException()
        return FakePdf(lines)
    }

    protected val marks =
        object : Marks {
            val all = HashMap<File, Int>()

            override fun find(file: File) = all[file] ?: 0

            override fun keep(
                file: File,
                page: Int,
            ) = all.set(file, page)
        }
    protected val keptHome =
        object : KeptHome {
            override var home: Home? = null // why: it is the store
        }
    protected val safe by lazy { Safe({ listOf(phone) }, Halves(folder.root.resolve("halves")), rounds = 10) }
    protected val finger = FakeFinger()
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    /** The folder goes after each test, and nothing may still work in it then. */
    @After fun rest() = runBlocking { withTimeout(20_000) { scope.coroutineContext.job.cancelAndJoin() } }

    protected val desk by lazy {
        download
        val archives = Archives(folder.root.resolve("inner"), freely = 10_000_000)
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
            keptHome = keptHome,
            installed = installed,
            pdfs = { file, password -> pdfOf(file, password) },
            marks = marks,
            safe = safe,
            finger = finger,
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
    var names = emptyList<String>() // why: a test has some
    val apks = HashSet<String>()

    override fun has(apk: File) = apk.name in apks

    override fun sizes() = uses

    override fun apps() = uses ?: names.map { AppUse(it, it) }
}

/** A finger that Android always knows. */
class FakeFinger : Finger {
    var kept: SafeKey? = null // why: it is the chip of the phone
    override val isReady = true
    override val isOn get() = kept != null

    override fun toClose(): Cipher = Cipher.getInstance("AES/GCM/NoPadding")

    override fun toOpen() = if (isOn) toClose() else null

    override fun keep(
        key: SafeKey,
        cipher: Cipher,
    ) {
        kept = key
    }

    override fun open(cipher: Cipher) = kept

    override fun forget() {
        kept = null
    }
}
