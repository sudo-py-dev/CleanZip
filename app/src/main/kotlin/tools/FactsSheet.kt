package com.cleanfolder.app.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cleanfolder.app.R
import com.cleanfolder.app.engine.Facts
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.KindIcon
import com.cleanfolder.app.ui.Sheet
import com.cleanfolder.app.ui.popsIn
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.ui.together
import java.text.NumberFormat

/** All that is known about the archive with this [name]. */
@Composable
fun FactsSheet(
    name: String,
    facts: Facts,
    onClose: () -> Unit,
) = Sheet(onClose) {
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        Row(Modifier, Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
            Box(Modifier.popsIn()) { KindIcon(Kind.ARCHIVE) }
            Text(together(name), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Line(stringResource(R.string.kind), facts.format)
            Line(stringResource(R.string.content), howMany(facts))
            Line(stringResource(R.string.size_here), sizeText(facts.weight))
            Line(stringResource(R.string.size_out), sizeText(facts.size))
            if (facts.size > facts.weight && facts.size > 0) {
                val saved = 1 - facts.weight.toDouble() / facts.size
                Line(stringResource(R.string.saved_space), NumberFormat.getPercentInstance().format(saved))
            }
            Line(stringResource(R.string.password), yesOrNo(facts.isLocked))
            if (facts.methods.isNotEmpty()) {
                Line(stringResource(R.string.method), together(facts.methods.joinToString(", ")))
            }
            if (facts.isSolid) Line(stringResource(R.string.solid), stringResource(R.string.yes))
        }
        if (facts.comment != null) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(stringResource(R.string.comment), style = MaterialTheme.typography.titleMedium)
                SelectionContainer { Text(facts.comment, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun howMany(facts: Facts): String {
    val files = pluralStringResource(R.plurals.files, facts.files, facts.files)
    if (facts.folders == 0) return files
    return "$files, ${pluralStringResource(R.plurals.folders, facts.folders, facts.folders)}"
}

@Composable
private fun yesOrNo(isSo: Boolean) = stringResource(if (isSo) R.string.yes else R.string.no)

@Composable
private fun Line(
    name: String,
    value: String,
) = Row(
    Modifier.fillMaxWidth().heightIn(min = Size.icon),
    Arrangement.spacedBy(Space.l),
    Alignment.CenterVertically,
) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Text(name, Modifier.weight(1f), quiet, style = MaterialTheme.typography.bodyMedium)
    Text(value, Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyLarge)
}
