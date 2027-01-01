package com.cleanfolder.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Read
import com.cleanfolder.app.pdf.FakePdf
import com.cleanfolder.app.pdf.Leaves
import com.cleanfolder.app.pdf.PdfActions
import com.cleanfolder.app.pdf.PdfScreen
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.io.File

/** A PDF, as it is read. */
class PdfPicturesTest(
    look: Look,
) : Pictures(look) {
    private val words =
        "Rental agreement example.org Page-3 between Noa and Daniel about the small apartment near the sea with two " +
            "rooms a kitchen and a balcony for one year from the first of May until the last day of April"
    private val texts = List(12) { if (it == 1) "bad" else words }

    private fun page(
        name: String,
        isDark: Boolean = false,
        notice: Notice? = null,
        press: (ComposeContentTestRule) -> Unit = {},
    ) {
        val file = File("Rental agreement for the apartment.pdf")
        val read = Read(file, Leaves(FakePdf(texts), Dispatchers.Unconfined), 0, isLocked = false)
        draw(name, press) { PdfScreen(read, isDark, notice, PdfActions(onPrint = {})) }
    }

    private fun ComposeContentTestRule.touchPage(what: TouchInjectionScope.() -> Unit) {
        onAllNodes(isRoot()).onLast().performTouchInput(what)
        mainClock.advanceTimeBy(1_000)
    }

    @Test fun plain() = page("pdf")

    @Test fun dark() = page("pdf-dark", isDark = true, notice = Notice.SavedAs("Rental agreement 3.png"))

    @Test
    fun search() =
        page("pdf-search") {
            it
                .onNodeWithContentDescription(
                    RuntimeEnvironment.getApplication().getString(R.string.search),
                ).performClick()
            it.mainClock.advanceTimeBy(1_000)
            it.onNode(hasSetTextAction()).performTextInput("the")
        }

    @Test
    fun broken() = page("pdf-broken") { it.touchPage { swipeUp(height * 0.6f, height * 0.3f, 1_500) } }

    @Test
    fun close() = page("pdf-close") { it.touchPage { doubleClick(Offset(width / 3f, height / 3f)) } }

    @Test
    fun chosen() =
        page("pdf-chosen") {
            it.touchPage {
                down(Offset(width * 0.4f, height * 0.29f))
                advanceEventTime(1_000)
                moveBy(Offset(width * 0.3f, height * 0.03f))
                up()
            }
        }
}
