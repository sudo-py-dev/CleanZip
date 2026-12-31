package com.cleanzip.app.opening

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

/** The apps that always open files with an ending. [app] is null when it is not on the phone any more. */
class Remembered(
    val ending: String,
    val app: OpenerApp?,
)

/** A touch chooses another app. [all] is null while it is read. */
@Composable
fun OpenersScreen(
    all: List<Remembered>?,
    onChange: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) = Page(stringResource(R.string.opening_apps), onBack = onBack) { modifier ->
    if (all == null) return@Page
    if (all.isEmpty()) return@Page Message(R.drawable.ic_apps, stringResource(R.string.no_openers), modifier)
    LazyColumn(modifier) {
        items(all, key = { it.ending }) { one ->
            val name = ".${one.ending}"
            val remove = stringResource(R.string.remove, together(name))
            val row = Modifier.animateItem(placementSpec = Motion.open()).lineBelow()
            ThingRow(
                { if (one.app == null) KindIcon(Kind.of(name)) else AppIcon(one.app.icon) },
                name,
                one.app?.label ?: stringResource(R.string.app_gone),
                row.clickable { onChange(one.ending) },
                end = { IconAction(R.drawable.ic_delete, remove) { onRemove(one.ending) } },
            )
        }
        item {
            Text(
                stringResource(R.string.openers_about),
                Modifier.animateItem(placementSpec = Motion.open()).padding(Space.l),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
