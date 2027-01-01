package com.cleanfolder.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cleanfolder.app.Scene.download
import com.cleanfolder.app.desk.Question
import com.cleanfolder.app.desk.QuestionActions
import com.cleanfolder.app.desk.QuestionDialog
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Faced
import com.cleanfolder.app.opening.LocalFaces
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/** The question before something is deleted, with its files in the bin. */
class DeletePicturesTest(
    look: Look,
) : Pictures(look) {
    private fun thing(
        name: String,
        kind: Kind = Kind.of(name),
    ) = Faced(name, kind, download.resolve(name))

    private val three = listOf(thing("Plan.pdf"), thing("Sunset.jpg"), thing("Sea.jpg"))
    private val long = thing("EYI Package_12-29-2026_delivery_to_the_customer_1798524954.zip")

    private fun ask(
        name: String,
        question: Question.Delete,
    ) = draw(name) {
        CompositionLocalProvider(LocalFaces provides SceneFaces) { QuestionDialog(question, QuestionActions()) }
    }

    @Test fun one() = ask("delete-one", Question.Delete(listOf(thing("Sunset.jpg")), 4_200_000) {})

    @Test fun orForGood() = ask("delete-or-good", Question.Delete(listOf(long), 473_000_000, goForGood = {}) {})

    @Test fun forGood() = ask("delete-for-good", Question.Delete(three.take(2), 6_200_000, isForGood = true) {})

    @Test fun folder() = ask("delete-folder", Question.Delete(listOf(thing("Work", Kind.FOLDER))) {})

    @Test fun inArchive() =
        ask("delete-archive", Question.Delete(three, 10_400_000, isForGood = true, archive = "Invoices.zip") {})

    /** They fall in, the lid closes, the sheet goes down, and only then the work begins. Once, also after two touches. */
    @Test
    fun motion() {
        var begun = 0 // why: counts the starts
        var asked by mutableStateOf<Question?>(null) // why: the test takes the question away
        asked =
            Question.Delete(three, 10_400_000) {
                begun++
                asked = null
            }
        draw("delete-0") {
            CompositionLocalProvider(LocalFaces provides SceneFaces) {
                asked?.let { QuestionDialog(it, QuestionActions()) }
            }
        }
        val button = compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.delete))
        button.performClick()
        button.performClick()
        assertEquals(0, begun)
        moments("delete")
        assertEquals(1, begun)
    }
}
