package com.cleanfolder.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.cleanfolder.app.crash.Crashes
import com.cleanfolder.app.crash.CrashesScreen
import com.cleanfolder.app.folders.FoldersActions
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.passwords.PasswordsScreen
import com.cleanfolder.app.passwords.Shown
import com.cleanfolder.app.settings.AboutActions
import com.cleanfolder.app.settings.AboutScreen
import com.cleanfolder.app.settings.ExtractTo
import com.cleanfolder.app.settings.Extracting
import com.cleanfolder.app.settings.ExtractingActions
import com.cleanfolder.app.settings.ExtractingScreen
import com.cleanfolder.app.settings.HelpScreen
import com.cleanfolder.app.settings.LicenseScreen
import com.cleanfolder.app.settings.LicensesScreen
import com.cleanfolder.app.settings.NewsScreen
import com.cleanfolder.app.settings.PrivacyScreen
import com.cleanfolder.app.settings.Settings
import com.cleanfolder.app.settings.SettingsActions
import com.cleanfolder.app.settings.SettingsScreen
import com.cleanfolder.app.settings.parts
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import com.cleanfolder.app.ui.Stage
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/** Settings, About, and what can be read there. */
class SettingsPicturesTest(
    look: Look,
) : Pictures(look) {
    @Test fun settings() =
        draw("settings") {
            SettingsScreen(Settings(), SettingsActions(), passwords = 2) { UpdateSettings {} }
        }

    /** The page comes a little from the side, and goes back again. */
    @Test
    fun intoSettings() {
        var isIn by mutableStateOf(false) // why: the test goes on to the next page
        draw("way-0") {
            Stage(isIn, if (isIn) 1 else 0) {
                if (isIn) {
                    SettingsScreen(Settings(), SettingsActions(), passwords = 2)
                } else {
                    FoldersScreen(Scene.way, Scene.state, FoldersActions())
                }
            }
        }
        listOf("in" to true, "back" to false).forEach { (name, now) ->
            compose.runOnUiThread {
                isIn = now
                Snapshot.sendApplyNotifications()
            }
            moments("way-$name")
        }
    }

    @Test fun settingsNoBrowser() =
        draw("settings-no-browser") { SettingsScreen(Settings(), SettingsActions(), hasNoBrowser = true) }

    @Test fun extracting() =
        draw("extracting") {
            val here = Extracting(ExtractTo.SAME, "/phone/Work")
            ExtractingScreen(here, "/Phone/Work", true, ExtractingActions(onClear = {}))
        }

    @Test fun help() = draw("help") { HelpScreen {} }

    @Test fun passwords() =
        draw("passwords") {
            PasswordsScreen(listOf("Trip.rar", "Work of last year.7z"), Shown("Trip.rar", "Sea-1234"), {}, {}, {})
        }

    @Test fun noPasswords() = draw("passwords-empty") { PasswordsScreen(emptyList(), null, {}, {}, {}) }

    @Test fun about() = draw("about") { AboutScreen(hasCrashed = false, AboutActions()) }

    @Test fun news() = draw("news") { NewsScreen {} }

    @Test fun privacy() = draw("privacy") { PrivacyScreen {} }

    @Test fun licenses() = draw("licenses") { LicensesScreen({}) {} }

    @Test fun license() = draw("license") { LicenseScreen(parts[2]) {} }

    @Test fun noCrash() = draw("crash-none") { CrashesScreen(crashes()) {} }

    @Test fun lastCrash() =
        draw("crash-last") {
            CrashesScreen(crashes().apply { keep("App: 0.1.1 (3)\nAndroid: 15 (API 35)\nCode: Desk.tap:91") }) {}
        }

    private fun crashes() = Crashes(RuntimeEnvironment.getApplication())
}
