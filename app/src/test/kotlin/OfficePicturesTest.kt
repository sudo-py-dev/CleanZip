package com.cleanfolder.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeUp
import com.cleanfolder.app.desk.Read
import com.cleanfolder.app.desk.Study
import com.cleanfolder.app.office.OfficeActions
import com.cleanfolder.app.office.OfficePictures
import com.cleanfolder.app.office.OfficeSamples
import com.cleanfolder.app.office.OfficeScreen
import com.cleanfolder.app.office.Show
import com.cleanfolder.app.office.SlidePress
import com.cleanfolder.app.office.SlidesPdf
import com.cleanfolder.app.pdf.Leaves
import com.cleanfolder.app.pdf.PdfActions
import com.cleanfolder.app.pdf.PdfScreen
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/** Files of Word, Excel and PowerPoint, as they are read. */
class OfficePicturesTest(
    look: Look,
) : Pictures(look) {
    private fun page(
        name: String,
        sample: String,
        isDark: Boolean = false,
        start: Int = 0,
        near: Float = 1f,
        press: (ComposeContentTestRule) -> Unit = {},
    ) {
        val open = OfficeSamples.open(sample)
        val study = Study(OfficeSamples.file(sample), open.office, OfficePictures(open.shots), start)
        val look = TextLook(hasDarkPaper = isDark, near = near)
        draw(name, {
            it.settle()
            press(it)
            it.settle()
        }) { OfficeScreen(study, look, null, OfficeActions(onPrint = {})) }
    }

    /** The measuring of a sheet and the pictures come from another thread. */
    private fun ComposeContentTestRule.settle() =
        repeat(20) {
            Thread.sleep(25)
            mainClock.advanceTimeBy(100)
        }

    private fun ComposeContentTestRule.touchPage(what: TouchInjectionScope.() -> Unit) {
        onAllNodes(isRoot()).onLast().performTouchInput(what)
        mainClock.advanceTimeBy(1_000)
    }

    private fun ComposeContentTestRule.press(name: Int) {
        onNodeWithContentDescription(RuntimeEnvironment.getApplication().getString(name)).performClick()
        mainClock.advanceTimeBy(1_000)
    }

    private fun ComposeContentTestRule.search(word: String) {
        press(R.string.search)
        onNode(hasSetTextAction()).performTextInput(word)
    }

    @Test fun word() = page("word", "trip.docx")

    @Test fun wordBelow() = page("word-below", "trip.docx", start = 6)

    @Test fun wordDark() = page("word-dark", "trip.docx", isDark = true)

    @Test fun wordNear() = page("word-near", "trip.docx", near = 1.8f)

    @Test fun wordSearch() = page("word-search", "trip.docx") { it.search("t") }

    @Test fun wordOld() = page("word-old", "trip.doc")

    @Test fun table() = page("excel", "budget.xlsx") { it.touchPage { click(0.45f, 0.3f) } }

    @Test fun tableDark() = page("excel-dark", "budget.xlsx", isDark = true)

    @Test fun tableMany() =
        page("excel-many", "budget.xlsx", start = 1) {
            it.touchPage {
                swipeUp(
                    height * 0.8f,
                    height * 0.3f,
                )
            }
        }

    @Test fun tableHebrew() = page("excel-hebrew", "budget.xlsx", start = 2)

    @Test fun tableSearch() = page("excel-search", "budget.xlsx") { it.search("9000") }

    @Test
    fun tableClose() =
        page("excel-close", "budget.xlsx") {
            it.touchPage {
                val middle = Offset(width / 2f, height / 2f)
                val (near, far) = Offset(40f, 0f) to Offset(110f, 0f)
                pinch(middle - near, middle - far, middle + near, middle + far)
            }
        }

    @Test
    fun tableArea() =
        page("excel-area", "budget.xlsx") {
            it.touchPage {
                down(Offset(width * 0.3f, height * 0.35f))
                advanceEventTime(1_000)
                moveBy(Offset(width * 0.4f, height * 0.06f))
                up()
            }
        }

    private fun TouchInjectionScope.click(
        x: Float,
        y: Float,
    ) {
        down(Offset(width * x, height * y))
        up()
    }

    private fun slides(
        name: String,
        sample: String,
        isDark: Boolean = false,
    ) {
        val open = OfficeSamples.open(sample)
        val pdf = SlidesPdf(open, open.office as Show)
        val read = Read(OfficeSamples.file(sample), Leaves(pdf, Dispatchers.Unconfined), 0, false, SlidePress(pdf))
        draw(name) { PdfScreen(read, isDark, null, PdfActions(onPrint = {})) }
    }

    @Test fun show() = slides("slides", "show.pptx")

    @Test fun showDark() = slides("slides-dark", "show.pptx", isDark = true)
}
