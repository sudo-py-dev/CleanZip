package com.cleanzip.app.update

import com.cleanzip.app.settings.Settings
import com.cleanzip.app.settings.SettingsActions
import com.cleanzip.app.settings.SettingsScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** The sheet in each of its states, and its rows in Settings. */
class UpdatePicturesTest(
    look: Look,
) : Pictures(look) {
    private val release =
        Release("0.2.0", listOf("Search in folders and archives.", "Add files to a ZIP or 7z.", "Small repairs."))

    private fun sheet(
        name: String,
        getting: Getting?,
    ) = draw("update-$name") { UpdateSheet(release, getting, UpdateActions()) }

    @Test fun new() = sheet("new", null)

    @Test fun notAllowed() = sheet("not-allowed", Getting.NotAllowed)

    @Test fun loading() = sheet("loading", Getting.Loading(64))

    @Test fun asking() = sheet("asking", Getting.Asking)

    @Test fun failed() = sheet("failed", Getting.Failed)

    @Test fun rows() =
        draw("settings-newer") {
            SettingsScreen(Settings(), SettingsActions()) { UpdateRows(UpdateState(newer = release), {}, {}) {} }
        }
}
