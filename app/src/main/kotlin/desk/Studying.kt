package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.office.Book
import com.cleanfolder.app.office.Office
import com.cleanfolder.app.office.OfficeFiles
import com.cleanfolder.app.office.OfficeLocked
import com.cleanfolder.app.office.OfficePictures
import com.cleanfolder.app.office.OpenOffice
import com.cleanfolder.app.office.Show
import com.cleanfolder.app.office.SlidesPdf
import com.cleanfolder.app.office.Story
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

/** The Word or Excel file that is open. */
class Study(
    val file: File,
    val office: Office,
    val pictures: OfficePictures,
    /** The part of the text, or the sheet, where the person stopped the last time. */
    val start: Int,
)

/** Opens the files of an office to read them. The file itself is never changed, and nothing in it is ever run. */
class Studying internal constructor(
    private val desk: MutableStateFlow<DeskState>,
    private val marks: Marks,
    private val viewed: Viewed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    /** Slides have the page of a PDF. */
    private val onSlides: (File, SlidesPdf) -> Unit,
) {
    private val now = MutableStateFlow<Study?>(null)
    val state: StateFlow<Study?> = now.asStateFlow()
    private var opening: Job? = null // why: another file makes the last one useless
    private var open: OpenOffice? = null // why: it is closed when the person leaves

    /** [onNoOffice]: nobody can read it here, but another app may. */
    fun open(
        file: File,
        onNoOffice: () -> Unit = {},
    ) {
        leave()
        desk.update { it.copy(notice = null) }
        opening =
            scope.launch {
                try {
                    val found = withContext(io) { OfficeFiles.open(file) }
                    val office = found.office
                    if (office is Show) return@launch onSlides(file, SlidesPdf(found, office))
                    open = found
                    val start =
                        withContext(io) { marks.find(file).coerceIn(0, (placesOf(office) - 1).coerceAtLeast(0)) }
                    now.value = Study(file, office, OfficePictures(found.shots), start)
                } catch (_: OfficeLocked) {
                    say(Notice.LockedOffice)
                    onNoOffice()
                } catch (_: IOException) {
                    say(Notice.Failed(Problem.CannotRead(file.name)))
                    onNoOffice()
                }
            }
    }

    private fun placesOf(office: Office) =
        when (office) {
            is Story -> office.lines.size
            is Book -> office.sheets.size
            is Show -> office.count
        }

    /** Each time the person comes to another part. What came out of an archive has no place to come back to. */
    fun reached(place: Int) {
        val file = now.value?.file ?: return
        if (!viewed.isIn(file)) scope.launch(io) { marks.keep(file, place) }
    }

    fun leave() {
        opening?.cancel()
        now.value = null
        val last = open ?: return
        open = null
        scope.launch(io) { last.close() }
    }

    private fun say(notice: Notice) = desk.update { it.copy(notice = notice) }
}
