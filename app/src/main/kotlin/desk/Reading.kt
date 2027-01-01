package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.PagePictures
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.office.Press
import com.cleanfolder.app.office.SlidePress
import com.cleanfolder.app.office.SlidesPdf
import com.cleanfolder.app.pdf.Leaves
import com.cleanfolder.app.pdf.Pdf
import com.cleanfolder.app.pdf.PdfLocked
import com.cleanfolder.app.pdf.PhonePdf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** On which page a person stopped to read. */
interface Marks {
    fun find(file: File): Int

    fun keep(
        file: File,
        page: Int,
    )
}

/** For who does not want to keep it. */
internal object NoMarks : Marks {
    override fun find(file: File) = 0

    override fun keep(
        file: File,
        page: Int,
    ) = Unit
}

/** The PDF that is open. */
class Read(
    val file: File,
    val leaves: Leaves,
    /** Where the person stopped the last time. */
    val start: Int,
    /** It needed a password, so nobody else can print it. */
    val isLocked: Boolean,
    /** These are slides, and Android cannot print them by itself. */
    val press: Press? = null,
)

/** A PDF that waits for its password. */
class LockedFile(
    val file: File,
    val wasWrong: Boolean,
    internal val onNoPdf: () -> Unit,
)

/** Opens a PDF to read it. The file itself is never changed. */
class Reading internal constructor(
    private val desk: MutableStateFlow<DeskState>,
    private val pdfs: (File, String?) -> Pdf,
    private val marks: Marks,
    private val pictures: PagePictures,
    private val viewed: Viewed,
    private val folders: Folders,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    /** There is a new file in the list. */
    private val onSaved: () -> Unit,
) {
    private val now = MutableStateFlow<Read?>(null)
    val state: StateFlow<Read?> = now.asStateFlow()
    private val asked = MutableStateFlow<LockedFile?>(null)
    val locked: StateFlow<LockedFile?> = asked.asStateFlow()
    private var opening: Job? = null // why: another file makes the last one useless

    /** [onNoPdf]: this phone cannot show it, but another app may. */
    fun open(
        file: File,
        password: String? = null,
        onNoPdf: () -> Unit = {},
    ) {
        leave()
        desk.update { it.copy(notice = null) }
        opening =
            scope.launch {
                try {
                    val read = withContext(io) { read(file, password) }
                    now.value = read
                } catch (_: PdfLocked) {
                    if (PhonePdf.knowsPasswords) {
                        asked.value = LockedFile(file, wasWrong = password != null, onNoPdf)
                    } else {
                        say(Notice.LockedPdf)
                        onNoPdf()
                    }
                } catch (_: IOException) {
                    say(Notice.Failed(Problem.CannotRead(file.name)))
                    onNoPdf()
                }
            }
    }

    /** The slides of a PowerPoint file have the same page as a PDF. */
    internal fun show(
        file: File,
        slides: SlidesPdf,
    ) {
        leave()
        if (slides.show.isBare) say(Notice.OnlyWords)
        now.value = Read(file, Leaves(slides, io), startOf(file, slides), isLocked = false, SlidePress(slides))
    }

    private fun startOf(
        file: File,
        pdf: Pdf,
    ) = marks.find(file).coerceIn(0, pdf.pages - 1)

    private fun read(
        file: File,
        password: String?,
    ): Read {
        val pdf = pdfs(file, password)
        if (pdf.pages == 0) throw IOException().also { pdf.close() }
        return Read(file, Leaves(pdf, io), startOf(file, pdf), isLocked = password != null)
    }

    fun unlock(password: String) = asked.value?.let { open(it.file, password, it.onNoPdf) }

    /** Each time the person comes to another page. What came out of an archive has no place to come back to. */
    fun reached(page: Int) {
        val file = now.value?.file ?: return
        if (!viewed.isIn(file)) scope.launch(io) { marks.keep(file, page) }
    }

    /** Beside the PDF, or beside the archive that it is in. */
    fun savePicture(page: Int) =
        picture(page, onDone = {
            say(Notice.SavedAs(it.name))
            onSaved()
        }) { file ->
            val archive = desk.value.opened?.item
            when {
                !viewed.isIn(file) -> file
                archive != null -> folders.besides(archive)?.resolve(file.name) ?: throw Problem.CannotWrite()
                else -> throw Problem.CannotWrite()
            }
        }

    /** Into the private place, from where another app may read it. */
    fun lendPicture(
        page: Int,
        onDone: (File) -> Unit,
    ) = picture(page, onDone) { viewed.placeFor(it.name) }

    private fun picture(
        page: Int,
        onDone: (File) -> Unit,
        /** The new one lies beside this. */
        beside: (File) -> File,
    ) {
        val read = now.value ?: return
        desk.update { it.copy(notice = null) }
        scope.launch {
            try {
                val picture = read.leaves.picture(page) ?: throw Problem.CannotRead(read.file.name)
                val name = "${read.file.nameWithoutExtension} ${page + 1}.png"
                onDone(withContext(io) { pictures.write(picture, beside(read.file).resolveSibling(name)) })
            } catch (problem: Problem) {
                say(Notice.Failed(problem))
            }
        }
    }

    fun leave() {
        opening?.cancel()
        asked.value = null
        val read = now.value ?: return
        now.value = null
        scope.launch { read.leaves.close() }
    }

    private fun say(notice: Notice) = desk.update { it.copy(notice = notice) }
}
