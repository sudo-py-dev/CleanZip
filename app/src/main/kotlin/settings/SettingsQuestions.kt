package com.cleanzip.app.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.engine.Format
import com.cleanzip.app.files.SortBy
import com.cleanzip.app.ui.ChoiceDialog
import com.cleanzip.app.ui.Tick
import com.cleanzip.app.ui.TicksDialog
import com.cleanzip.app.ui.theme.Appearance

internal enum class Asked { THEME, LANGUAGE, SORT, SHOWS, FIRST, FORMAT }

@Composable
internal fun Question(
    asked: Asked,
    settings: Settings,
    actions: SettingsActions,
    onClose: () -> Unit,
) {
    val listing = settings.listing
    val change = { how: (Listing) -> Listing -> actions.onChange { it.copy(listing = how(it.listing)) } }
    when (asked) {
        Asked.THEME -> {
            val choices = Appearance.entries.map { it to stringResource(it.label) }
            ChoiceDialog(
                R.drawable.ic_palette,
                stringResource(R.string.theme),
                choices,
                settings.appearance,
                actions.onAppearance,
                onClose,
            )
        }
        Asked.LANGUAGE -> {
            val choices = (listOf("") + languages).map { it to nameOrPhone(it) }
            ChoiceDialog(
                R.drawable.ic_language,
                stringResource(R.string.language),
                choices,
                settings.language,
                actions.onLanguage,
                onClose,
            )
        }
        Asked.SORT -> {
            val choices = SortBy.entries.map { it to stringResource(it.label) }
            val choose = { sort: SortBy -> change { it.copy(look = it.look.copy(sort = sort)) } }
            ChoiceDialog(
                R.drawable.ic_sort,
                stringResource(R.string.sort_files),
                choices,
                listing.look.sort,
                choose,
                onClose,
            )
        }
        Asked.SHOWS -> {
            val ticks =
                listOf(
                    Tick(stringResource(R.string.dates), listing.hasDates) { on -> change { it.copy(hasDates = on) } },
                    Tick(stringResource(R.string.sizes_of_files), listing.hasSizes) { on ->
                        change { it.copy(hasSizes = on) }
                    },
                    Tick(stringResource(R.string.hidden_files), listing.look.hasHidden) { on ->
                        change { it.copy(look = it.look.copy(hasHidden = on)) }
                    },
                )
            TicksDialog(R.drawable.ic_list, stringResource(R.string.shows), ticks, onClose)
        }
        Asked.FIRST -> {
            val choices = FirstFolder.entries.map { it to stringResource(it.label) }
            val choose = { first: FirstFolder -> change { it.copy(first = first) } }
            ChoiceDialog(
                R.drawable.ic_home,
                stringResource(R.string.first_folder),
                choices,
                listing.first,
                choose,
                onClose,
            )
        }
        Asked.FORMAT -> {
            val choices = Format.entries.map { it to it.title }
            val choose = { format: Format -> actions.onChange { it.copy(format = format) } }
            ChoiceDialog(
                R.drawable.ic_package,
                stringResource(R.string.compress_as),
                choices,
                settings.format,
                choose,
                onClose,
            )
        }
    }
}

@Composable
internal fun nameOrPhone(code: String) =
    if (code.isEmpty()) stringResource(R.string.same_as_phone) else languageName(code)

@get:StringRes
internal val Appearance.label
    get() =
        when (this) {
            Appearance.SYSTEM -> R.string.same_as_phone
            Appearance.LIGHT -> R.string.light
            Appearance.DARK -> R.string.dark
        }

@get:StringRes
internal val SortBy.label
    get() =
        when (this) {
            SortBy.NAME -> R.string.by_name
            SortBy.NEWEST -> R.string.by_newest
            SortBy.BIGGEST -> R.string.by_biggest
            SortBy.KIND -> R.string.by_kind
        }

@get:StringRes
internal val FirstFolder.label
    get() =
        when (this) {
            FirstFolder.PHONE -> R.string.phone
            FirstFolder.DOWNLOAD -> R.string.download_folder
            FirstFolder.LAST -> R.string.last_folder
        }

@get:StringRes
internal val ExtractTo.label
    get() =
        when (this) {
            ExtractTo.BESIDE -> R.string.beside_archive
            ExtractTo.SAME -> R.string.same_folder
            ExtractTo.ASK -> R.string.ask_each_time
        }
