package com.cleanzip.app.compress

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Level
import com.cleanzip.app.engine.Recipe
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.AppCard
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Chips
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.LineField
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PasswordField
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.TickRow
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Space

/** What the chosen files become, or an archive of another kind. The top says it, and everything below changes it. */
@Composable
fun CompressScreen(
    stuff: Stuff,
    onBack: () -> Unit,
    onStart: (Recipe) -> Unit,
    draft: Draft = rememberDraft(stuff),
) {
    val title = stringResource(if (stuff.isArchive) R.string.convert else R.string.compress)
    val icon = if (stuff.isArchive) R.drawable.ic_convert else R.drawable.ic_compress
    Page(
        title,
        onBack = onBack,
        bottom = { WorkButton(ButtonJob(title, icon, isOn = draft.isGood) { onStart(draft.recipe(stuff)) }) },
    ) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState())) {
            Result(stuff, draft)
            AppCard { NameAndKind(draft) }
            AnimatedVisibility(draft.format.canLock) { AppCard { Lock(draft, stuff.wasLocked) } }
            AppCard { More(draft, canDelete = !stuff.isArchive) }
        }
    }
}

@Composable
private fun Result(
    stuff: Stuff,
    draft: Draft,
) {
    val target = draft.target(stuff.folder)
    val count = pluralStringResource(R.plurals.files, stuff.files, stuff.files)
    ThingRow(
        { KindIcon(Kind.ARCHIVE) },
        target.name,
        stuff.size?.let { sizeText(it) },
        Modifier.background(MaterialTheme.colorScheme.surfaceContainer).lineBelow(),
        under = {
            Quiet(stringResource(R.string.from_folder, count, short(stuff.from)))
            if (target.name != draft.fullName()) Quiet(stringResource(R.string.name_exists))
        },
    )
}

@Composable
private fun Quiet(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
private fun ColumnScope.NameAndKind(draft: Draft) {
    LineField(draft.name, { draft.name = it }, stringResource(R.string.name))
    Chips(
        Format.entries.map { it to it.title },
        draft.format,
        { draft.format = it },
        inLine = 3,
    )
    Quiet(
        stringResource(
            when (draft.format) {
                Format.ZIP -> R.string.zip_about
                Format.SEVEN_ZIP -> R.string.seven_about
                Format.TAR -> R.string.tar_about
                Format.TAR_GZ -> R.string.tar_gz_about
                Format.TAR_XZ -> R.string.tar_xz_about
            },
        ),
    )
    val offers = draft.format.levels
    var last by remember { mutableStateOf(offers) } // why: these choices stay while they slide away for a TAR
    if (offers.isNotEmpty()) last = offers
    AnimatedVisibility(offers.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Title(stringResource(R.string.strength))
            val levels =
                listOf(
                    Level.NONE to R.string.level_none,
                    Level.FAST to R.string.level_fast,
                    Level.NORMAL to R.string.level_normal,
                    Level.SMALLEST to R.string.level_smallest,
                )
            val offered = levels.filter { (level, _) -> level in last }
            Chips(offered.map { (level, text) -> level to stringResource(text) }, draft.strength, { draft.level = it })
        }
    }
}

@Composable
private fun ColumnScope.Lock(
    draft: Draft,
    wasLocked: Boolean,
) {
    val isWrong = !draft.isPasswordGood
    val hasPassword = draft.password.text.isNotEmpty()
    val hint =
        when {
            isWrong -> R.string.zip_password
            hasPassword -> R.string.password_lost
            wasLocked -> R.string.password_not_taken
            else -> null
        }
    PasswordField(
        draft.password,
        hint?.let { stringResource(it) },
        isWrong,
        onDone = {},
        label = stringResource(R.string.password_if),
    )
    AnimatedVisibility(hasPassword && draft.format == Format.SEVEN_ZIP) {
        val about = stringResource(R.string.hide_names_about)
        TickRow(stringResource(R.string.hide_names), draft.hidesNames, about, Space.none) { draft.hidesNames = it }
    }
}

@Composable
private fun ColumnScope.More(
    draft: Draft,
    canDelete: Boolean,
) {
    Title(stringResource(R.string.split))
    val sizes = PART_SIZES.map { it to sizeText(it) }
    val all =
        listOf(WHOLE to stringResource(R.string.one_file)) + sizes + (OTHER to stringResource(R.string.other_size))
    Chips(all, draft.part, { draft.part = it }, inLine = 3)
    AnimatedVisibility(draft.part == OTHER) {
        LineField(
            draft.otherPart,
            { draft.otherPart = it.filter(Char::isDigit).take(MOST_DIGITS) },
            stringResource(R.string.part_size),
            keyboard = DIGITS,
        )
    }
    if (!canDelete) return
    val about = stringResource(R.string.delete_originals_about)
    TickRow(stringResource(R.string.delete_originals), draft.deletesSources, about, Space.none) {
        draft.deletesSources = it
    }
}
