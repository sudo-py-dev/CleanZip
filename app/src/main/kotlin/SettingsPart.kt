package com.cleanzip.app

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.browse
import com.cleanzip.app.crash.Crashes
import com.cleanzip.app.crash.CrashesScreen
import com.cleanzip.app.crash.Place
import com.cleanzip.app.settings.AboutActions
import com.cleanzip.app.settings.AboutScreen
import com.cleanzip.app.settings.LicenseScreen
import com.cleanzip.app.settings.LicensesScreen
import com.cleanzip.app.settings.NewsScreen
import com.cleanzip.app.settings.PrivacyScreen
import com.cleanzip.app.settings.REPOSITORY
import com.cleanzip.app.settings.SettingsActions
import com.cleanzip.app.settings.SettingsScreen
import com.cleanzip.app.settings.chooseLanguage
import com.cleanzip.app.settings.chosenLanguage
import com.cleanzip.app.settings.parts
import com.cleanzip.app.ui.theme.Appearance

/** The screens behind the gear, and where Back leads from each. */
private enum class Room(
    val before: Room?,
) {
    SETTINGS(null),
    PASSWORDS(SETTINGS),
    NEWS(SETTINGS),
    ABOUT(SETTINGS),
    PRIVACY(ABOUT),
    LICENSES(ABOUT),
    LICENSE(LICENSES),
    CRASHES(ABOUT),
}

@Composable
internal fun SettingsPart(onLeave: () -> Unit) {
    // why: Compose keeps all three over a turn of the phone, and over a change of the language
    var room by rememberSaveable { mutableStateOf(Room.SETTINGS) }
    var part by rememberSaveable { mutableIntStateOf(0) }
    var hasNoBrowser by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val onBack = {
        hasNoBrowser = false
        room.before?.let { room = it } ?: onLeave()
    }
    val onLink = { page: String -> hasNoBrowser = !context.browse(page) }
    SideEffect { Place.screen = room.name }
    BackHandler(onBack = onBack)
    // Each one is as it was, also how far it was scrolled
    rememberSaveableStateHolder().SaveableStateProvider(room) {
        when (room) {
            Room.SETTINGS -> TheSettings(hasNoBrowser, onLink, { room = it }, onBack)
            Room.PASSWORDS -> PasswordsPart(onBack)
            Room.NEWS -> NewsScreen(onBack)
            Room.ABOUT -> {
                val actions =
                    AboutActions(
                        onSource = { onLink(REPOSITORY) },
                        onPrivacy = { room = Room.PRIVACY },
                        onLicenses = { room = Room.LICENSES },
                        onCrashes = { room = Room.CRASHES },
                        onBack = onBack,
                    )
                AboutScreen(remember { Crashes(context).last != null }, actions, hasNoBrowser)
            }
            Room.PRIVACY -> PrivacyScreen(onBack)
            Room.LICENSES ->
                LicensesScreen(
                    {
                        part = parts.indexOf(it)
                        room = Room.LICENSE
                    },
                    onBack,
                )
            Room.LICENSE -> LicenseScreen(parts[part], onBack)
            Room.CRASHES -> CrashesScreen(remember { Crashes(context) }, onBack)
        }
    }
}

@Composable
private fun TheSettings(
    hasNoBrowser: Boolean,
    onLink: (String) -> Unit,
    onRoom: (Room) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity: Activity? = LocalActivity.current
    val store = (context.applicationContext as CleanZipApp).settings
    val settings by store.state.collectAsStateWithLifecycle()
    val actions =
        SettingsActions(
            onAppearance = { chosen ->
                store.change { it.copy(appearance = chosen) }
                context.startIn(chosen)
            },
            onLanguage = { activity?.chooseLanguage(it, store) },
            onExtractTo = { chosen -> store.change { it.copy(extractTo = chosen) } },
            onFormat = { chosen -> store.change { it.copy(format = chosen) } },
            onPasswords = { onRoom(Room.PASSWORDS) },
            onNews = { onRoom(Room.NEWS) },
            onFeedback = { onLink("$REPOSITORY/issues/new/choose") },
            onAbout = { onRoom(Room.ABOUT) },
            onBack = onBack,
        )
    val language = context.chosenLanguage(settings.language)
    val names by (context.applicationContext as CleanZipApp).passwords.names.collectAsStateWithLifecycle()
    SettingsScreen(settings.copy(language = language), actions, hasNoBrowser, names.size) { UpdateSettings(onLink) }
}

/** The empty window that Android shows first has the chosen theme too. Before Android 12 it has the one of the phone. */
private fun Context.startIn(chosen: Appearance) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    getSystemService(UiModeManager::class.java).setApplicationNightMode(
        when (chosen) {
            Appearance.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            Appearance.LIGHT -> UiModeManager.MODE_NIGHT_NO
            Appearance.DARK -> UiModeManager.MODE_NIGHT_YES
        },
    )
}
