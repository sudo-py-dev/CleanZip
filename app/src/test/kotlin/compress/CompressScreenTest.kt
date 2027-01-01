package com.cleanfolder.app.compress

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.cleanfolder.app.engine.Format
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** What slides away is still drawn for a moment, with what is chosen now. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class CompressScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `every kind can be chosen after every other one`() {
        compose.setContent { CompressScreen(Stuff("Trip", File("/phone"), "Download", 3, 9_000), {}, {}) }
        val ways = Format.entries.flatMap { from -> Format.entries.map { from to it } }
        ways.flatMap { it.toList() }.forEach { format ->
            compose.onNodeWithText(format.title).performScrollTo().performClick()
            compose.onNodeWithText(format.title).assertIsSelected()
        }
    }

    @Test
    fun `the strength is there again after a TAR`() {
        compose.setContent { CompressScreen(Stuff("Trip", File("/phone"), "Download", 3, 9_000), {}, {}) }
        compose.onNodeWithText("TAR").performClick()
        compose.onNodeWithText("How strong").assertDoesNotExist()
        compose.onNodeWithText("7z").performClick()
        compose.onNodeWithText("How strong").performScrollTo().assertIsDisplayed()
    }
}
