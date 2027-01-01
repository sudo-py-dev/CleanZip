package com.cleanfolder.app.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.AppCard
import com.cleanfolder.app.ui.EnglishText
import com.cleanfolder.app.ui.NewPoint
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.RowsCard
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.ui.together

private val Between = Arrangement.spacedBy(Space.m)
private val Around = PaddingValues(Space.l)

/** Every version, and what came with it. */
@Composable
fun NewsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val news = remember { newsIn(context.textOf("CHANGELOG.md")) }
    Page(stringResource(R.string.whats_new), onBack = onBack) { modifier ->
        LazyColumn(modifier) {
            items(news, { it.version }) { one ->
                AppCard {
                    Text(one.version, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    one.points.forEach { NewPoint(it) }
                }
            }
        }
    }
}

/** What stays, and the little that leaves the phone. The second one is another one in the version for Google Play. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) =
    Page(stringResource(R.string.privacy), onBack = onBack) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState())) {
            Fact(R.drawable.ic_folder, R.string.privacy_files, R.string.privacy_files_about)
            Fact(R.drawable.ic_language, R.string.privacy_internet, R.string.privacy_internet_about)
            Fact(R.drawable.ic_lock, R.string.privacy_passwords, R.string.privacy_passwords_about)
            Fact(R.drawable.ic_fingerprint, R.string.safe_folder, R.string.privacy_safe_about)
            Fact(R.drawable.ic_warning, R.string.privacy_crash, R.string.privacy_crash_about)
        }
    }

/** What the small icons do, and where things are. */
@Composable
fun HelpScreen(onBack: () -> Unit) =
    Page(stringResource(R.string.help), onBack = onBack) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState())) {
            Fact(R.drawable.ic_folder_open, R.string.help_open, R.string.help_open_about)
            Fact(R.drawable.ic_file, R.string.help_files, R.string.help_files_about)
            Fact(R.drawable.ic_extract, R.string.extract, R.string.help_extract_about)
            Fact(R.drawable.ic_package, R.string.add, R.string.help_add_about)
            Fact(R.drawable.ic_move, R.string.help_move, R.string.help_move_about)
            Fact(R.drawable.ic_delete, R.string.delete, R.string.help_delete_about)
            Fact(R.drawable.ic_search, R.string.search, R.string.search_about)
            Fact(R.drawable.ic_more, R.string.more, R.string.help_more_about)
            Fact(R.drawable.ic_star, R.string.favorites, R.string.help_favorites_about)
            Fact(R.drawable.ic_lock, R.string.safe_folder, R.string.help_safe_about)
        }
    }

@Composable
private fun Fact(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes about: Int,
) = AppCard {
    Row(horizontalArrangement = Between, verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(Size.icon), MaterialTheme.colorScheme.secondary)
        Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    }
    Text(stringResource(about), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun LicensesScreen(
    onPart: (Part) -> Unit,
    onBack: () -> Unit,
) = Page(stringResource(R.string.licenses), onBack = onBack) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        AppCard { Text(stringResource(R.string.no_rar), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        RowsCard {
            parts.forEach {
                PressRow(
                    R.drawable.ic_description,
                    together(it.name),
                    value = it.license,
                ) { onPart(it) }
            }
        }
    }
}

/** A license is long, so only the paragraphs that are seen are drawn. */
@Composable
fun LicenseScreen(
    part: Part,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val paragraphs = remember(part) { paragraphsOf(context.textOf(part.file)) }
    Page(together(part.name), onBack = onBack) { modifier ->
        SelectionContainer(modifier) {
            LazyColumn(contentPadding = Around, verticalArrangement = Between) {
                items(paragraphs) { EnglishText(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
