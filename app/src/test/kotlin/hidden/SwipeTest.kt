package com.cleanzip.app.hidden

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.desk.Inside
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.desk.Read
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.Way
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.inside.contents
import com.cleanzip.app.pdf.FakePdf
import com.cleanzip.app.pdf.Leaves
import com.cleanzip.app.pdf.PdfActions
import com.cleanzip.app.pdf.PdfScreen
import com.cleanzip.app.ui.theme.AppTheme
import com.cleanzip.app.ui.theme.Appearance
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class SwipeTest {
    @get:Rule val compose = createComposeRule()

    private val place = File("/phone")
    private val names = List(300) { if (it % 3 == 0) "a$it.zip" else "a$it.jpg" }
    private val all = names.map { Item(place.resolve(it), Kind.of(it), 1) }
    private val inside =
        contents(*Array(300) { "f/$it.jpg" }).let { contents ->
            Tree.of(contents).let { Inside(contents, it, Tree.startOf(it)) }
        }
    private val start = DeskState(place, all)
    private var state by mutableStateOf(start) // why: archives open and files leave

    /** The first change begins to open an archive, the next one is after it: a new folder and fewer files. */
    private fun change() {
        val archive = place.resolve("a6.zip")
        val made = Item(place.resolve("a6"), Kind.FOLDER, 1)
        state =
            if (state.opened == null) {
                state.copy(opened = Opened(archive), fresh = null)
            } else {
                state.copy(items = all.drop(4) + made, opened = null, fresh = Fresh(listOf(made.file), archive))
            }
    }

    @Test
    fun `swipes never end the app, also while archives open and close`() =
        compose.swipeAtRandom(start = { state = start }, change = ::change) {
            AppTheme(Appearance.LIGHT) { FoldersScreen(Way("a", "a"), state, FoldersActions()) }
        }

    @Test
    fun `swipes in a long archive never end the app`() =
        compose.swipeAtRandom {
            val opened = Opened(place.resolve("a.zip"), inside)
            AppTheme(Appearance.LIGHT) {
                InsideScreen(inside.start, start.copy(opened = opened), Way("a", "a"), FoldersActions()) {}
            }
        }

    @Test
    fun `the pages of a PDF, with a broken one`() {
        val pages = List(30) { if (it % 7 == 3) "bad" else "Trip to the sea" }
        val read = Read(File("a.pdf"), Leaves(FakePdf(pages), Dispatchers.Unconfined), 3, isLocked = false)
        compose.swipeAtRandom(seeds = 1..30) {
            AppTheme(Appearance.LIGHT) { PdfScreen(read, isDark = false, null, PdfActions()) }
        }
    }
}
