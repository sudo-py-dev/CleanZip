package com.cleanzip.app.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleanzip.app.R
import com.cleanzip.app.folders.Way
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowsCard
import com.cleanzip.app.ui.Sheet
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together
import java.io.File

/** Folders that are found again with one touch. [here] can be added, and is null when it is one already. */
@Composable
fun FavoritesSheet(
    favorites: List<Pair<File, Way>>,
    here: Way?,
    onOpen: (File) -> Unit,
    onAdd: () -> Unit,
    onRemove: (File) -> Unit,
    onClose: () -> Unit,
) = Sheet(onClose) {
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(R.string.favorites),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        if (favorites.isEmpty()) {
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            Text(stringResource(R.string.no_favorites), color = quiet, style = MaterialTheme.typography.bodyMedium)
        } else {
            RowsCard {
                favorites.forEach { (folder, way) ->
                    val remove = stringResource(R.string.remove, together(way.name))
                    val end = @Composable { IconAction(R.drawable.ic_close, remove) { onRemove(folder) } }
                    PressRow(R.drawable.ic_folder, together(way.name), value = way.path, control = end) {
                        onClose()
                        onOpen(folder)
                    }
                }
            }
        }
        if (here != null) {
            val add = stringResource(R.string.add_folder, together(here.name))
            RowsCard { PressRow(R.drawable.ic_add, add, control = {}, onClick = onAdd) }
        }
    }
}
