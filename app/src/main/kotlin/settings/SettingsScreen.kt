package com.cleanzip.app.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.BuildConfig
import com.cleanzip.app.R
import com.cleanzip.app.engine.Format
import com.cleanzip.app.ui.ChoiceDialog
import com.cleanzip.app.ui.Group
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.theme.Appearance
import com.cleanzip.app.ui.theme.Space

class SettingsActions(
    val onAppearance: (Appearance) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onExtractTo: (ExtractTo) -> Unit = {},
    val onFormat: (Format) -> Unit = {},
    val onPasswords: () -> Unit = {},
    val onNews: () -> Unit = {},
    val onFeedback: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onBack: () -> Unit = {},
)

private enum class Asked { THEME, LANGUAGE, EXTRACT_TO, FORMAT }

/** [settings] has the language that is really chosen. [updates] are rows only where the app updates itself. */
@Composable
fun SettingsScreen(
    settings: Settings,
    actions: SettingsActions,
    hasNoBrowser: Boolean = false,
    /** How many passwords are saved. */
    passwords: Int = 0,
    updates: @Composable ColumnScope.() -> Unit = {},
) = Page(stringResource(R.string.settings), onBack = actions.onBack) { modifier ->
    var asked by rememberSaveable { mutableStateOf<Asked?>(null) } // why: Compose keeps the open question in here
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l)) {
        Group(stringResource(R.string.appearance)) {
            val theme = stringResource(settings.appearance.label)
            PressRow(R.drawable.ic_palette, stringResource(R.string.theme), value = theme) { asked = Asked.THEME }
            val language = nameOrPhone(settings.language)
            PressRow(R.drawable.ic_language, stringResource(R.string.language), value = language) {
                asked =
                    Asked.LANGUAGE
            }
        }
        Group(stringResource(R.string.archives)) {
            val place = stringResource(settings.extractTo.label)
            PressRow(R.drawable.ic_folder, stringResource(R.string.extract_to), value = place) {
                asked =
                    Asked.EXTRACT_TO
            }
            val kind = settings.format.title
            PressRow(R.drawable.ic_archive, stringResource(R.string.compress_as), value = kind) { asked = Asked.FORMAT }
            val count =
                when (passwords) {
                    0 -> stringResource(R.string.none)
                    else -> pluralStringResource(R.plurals.kept_passwords, passwords, passwords)
                }
            val title = stringResource(R.string.saved_passwords)
            PressRow(R.drawable.ic_key, title, value = count, onClick = actions.onPasswords)
        }
        Group(stringResource(R.string.support)) {
            updates()
            PressRow(R.drawable.ic_star, stringResource(R.string.whats_new), onClick = actions.onNews)
            Link(R.drawable.ic_chat, stringResource(R.string.send_feedback), onClick = actions.onFeedback)
            val version = BuildConfig.VERSION_NAME
            PressRow(R.drawable.ic_info, stringResource(R.string.about), value = version, onClick = actions.onAbout)
        }
        if (hasNoBrowser) NoBrowser()
    }
    asked?.let { Question(it, settings, actions) { asked = null } }
}

@Composable
private fun Question(
    asked: Asked,
    settings: Settings,
    actions: SettingsActions,
    onClose: () -> Unit,
) = when (asked) {
    Asked.THEME -> {
        val choices = Appearance.entries.map { it to stringResource(it.label) }
        ChoiceDialog(stringResource(R.string.theme), choices, settings.appearance, actions.onAppearance, onClose)
    }
    Asked.LANGUAGE -> {
        val choices = (listOf("") + languages).map { it to nameOrPhone(it) }
        ChoiceDialog(stringResource(R.string.language), choices, settings.language, actions.onLanguage, onClose)
    }
    Asked.EXTRACT_TO -> {
        val choices = ExtractTo.entries.map { it to stringResource(it.label) }
        ChoiceDialog(stringResource(R.string.extract_to), choices, settings.extractTo, actions.onExtractTo, onClose)
    }
    Asked.FORMAT -> {
        val choices = Format.entries.map { it to it.title }
        ChoiceDialog(stringResource(R.string.compress_as), choices, settings.format, actions.onFormat, onClose)
    }
}

@Composable
private fun nameOrPhone(code: String) =
    if (code.isEmpty()) stringResource(R.string.same_as_phone) else languageName(code)

@get:StringRes
private val Appearance.label
    get() =
        when (this) {
            Appearance.SYSTEM -> R.string.same_as_phone
            Appearance.LIGHT -> R.string.light
            Appearance.DARK -> R.string.dark
        }

@get:StringRes
private val ExtractTo.label
    get() =
        when (this) {
            ExtractTo.NEW_FOLDER -> R.string.new_folder_beside
            ExtractTo.ASK -> R.string.ask_each_time
        }
