package com.cleanfolder.app.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.Pictures
import org.junit.Test

/** The sheet in each of its states, and its rows in Settings. */
class UpdatePicturesTest(
    look: Look,
) : Pictures(look) {
    private val release =
        Release("9.0.0", listOf("Search in folders and archives.", "Add files to a ZIP or 7z.", "Small repairs."))

    private fun sheet(
        name: String,
        getting: Getting?,
    ) = draw("update-$name") { UpdateSheet(release, getting, UpdateActions()) }

    @Test fun new() = sheet("new", null)

    @Test fun notAllowed() = sheet("not-allowed", Getting.NotAllowed)

    @Test fun loading() = sheet("loading", Getting.Loading(64))

    @Test fun asking() = sheet("asking", Getting.Asking)

    @Test fun failed() = sheet("failed", Getting.Failed)

    private val state = UpdateState(answer = Answer.NEWEST, last = 1_798_700_000_000)

    @Test fun rows() =
        draw("update-rows") {
            Page("Updates", onBack = {}) { modifier ->
                Column(modifier.verticalScroll(rememberScrollState())) {
                    UpdateRows(state, {}, {}) {}
                    UpdateRows(state.copy(newer = release), {}, {}) {}
                }
            }
        }
}
