package com.cleanzip.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import com.cleanzip.app.ui.Group
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.theme.Appearance
import com.cleanzip.app.ui.together

class SettingsActions(
    val onChange: ((Settings) -> Settings) -> Unit = {},
    /** These two are for Android to know as well. */
    val onAppearance: (Appearance) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onExtracting: () -> Unit = {},
    val onPasswords: () -> Unit = {},
    val onOpeners: () -> Unit = {},
    val onNews: () -> Unit = {},
    val onFeedback: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onHelp: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** [settings] has the language that is really chosen. [updates] are rows only where the app updates itself. */
@Composable
fun SettingsScreen(
    settings: Settings,
    actions: SettingsActions,
    hasNoBrowser: Boolean = false,
    /** How many passwords are saved. */
    passwords: Int = 0,
    updates: @Composable ColumnScope.() -> Unit = {},
) = Page(
    stringResource(R.string.settings),
    onBack = actions.onBack,
    end = {
        IconAction(R.drawable.ic_info, stringResource(R.string.about), onClick = actions.onAbout)
        IconAction(R.drawable.ic_help, stringResource(R.string.help), onClick = actions.onHelp)
    },
) { modifier ->
    var asked by rememberSaveable { mutableStateOf<Asked?>(null) } // why: Compose keeps the open question in here
    val ask = { what: Asked -> { asked = what } }
    Column(modifier.verticalScroll(rememberScrollState())) {
        Group(stringResource(R.string.appearance)) {
            val theme = stringResource(settings.appearance.label)
            val language = nameOrPhone(settings.language)
            PressRow(R.drawable.ic_palette, stringResource(R.string.theme), value = theme, onClick = ask(Asked.THEME))
            val title = stringResource(R.string.language)
            PressRow(R.drawable.ic_language, title, value = language, onClick = ask(Asked.LANGUAGE))
        }
        Group(stringResource(R.string.list_of_files)) {
            Files(settings.listing, ask)
            val endings = settings.openers.keys.joinToString { together(".$it") }
            val chosen = endings.ifEmpty { stringResource(R.string.none) }
            val title = stringResource(R.string.opening_apps)
            PressRow(R.drawable.ic_apps, title, value = chosen, onClick = actions.onOpeners)
        }
        Group(stringResource(R.string.archives)) { Archives(settings, passwords, actions, ask(Asked.FORMAT)) }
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
private fun Files(
    listing: Listing,
    ask: (Asked) -> () -> Unit,
) {
    val sort = stringResource(listing.look.sort.label)
    val first = stringResource(listing.first.label)
    val shown =
        listOfNotNull(
            stringResource(R.string.dates).takeIf { listing.hasDates },
            stringResource(R.string.sizes_of_files).takeIf { listing.hasSizes },
            stringResource(R.string.hidden_files).takeIf { listing.look.hasHidden },
        ).joinToString().ifEmpty { stringResource(R.string.only_names) }
    PressRow(R.drawable.ic_sort, stringResource(R.string.sort_files), value = sort, onClick = ask(Asked.SORT))
    PressRow(R.drawable.ic_list, stringResource(R.string.shows), value = shown, onClick = ask(Asked.SHOWS))
    PressRow(R.drawable.ic_home, stringResource(R.string.first_folder), value = first, onClick = ask(Asked.FIRST))
}

@Composable
private fun Archives(
    settings: Settings,
    passwords: Int,
    actions: SettingsActions,
    onFormat: () -> Unit,
) {
    val place = stringResource(settings.extracting.to.label)
    PressRow(
        R.drawable.ic_extract,
        stringResource(R.string.extracting_page),
        value = place,
        onClick = actions.onExtracting,
    )
    val kind = settings.format.title
    PressRow(R.drawable.ic_package, stringResource(R.string.compress_as), value = kind, onClick = onFormat)
    val count =
        when (passwords) {
            0 -> stringResource(R.string.none)
            else -> pluralStringResource(R.plurals.kept_passwords, passwords, passwords)
        }
    PressRow(R.drawable.ic_key, stringResource(R.string.saved_passwords), value = count, onClick = actions.onPasswords)
}
