package com.cleanzip.app.passwords

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.NameRow
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

/** One password that is on the screen. [text] is null when the phone cannot open it any more. */
class Shown(
    val name: String,
    val text: String?,
)

/** The archives whose passwords are saved. A touch shows one, after the finger. */
@Composable
fun PasswordsScreen(
    names: List<String>,
    shown: Shown?,
    onShow: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) = Page(stringResource(R.string.saved_passwords), onBack = onBack) { modifier ->
    if (names.isEmpty()) return@Page Message(R.drawable.ic_key, stringResource(R.string.no_passwords), modifier)
    LazyColumn(modifier) {
        items(names, key = { it }) { name ->
            val remove = stringResource(R.string.remove, together(name))
            val value =
                if (shown?.name == name) {
                    shown.text?.let(::together) ?: stringResource(R.string.cannot_open_password)
                } else {
                    stringResource(R.string.touch_to_show)
                }
            val end = @Composable { IconAction(R.drawable.ic_delete, remove) { onRemove(name) } }
            val row = Modifier.animateItem(placementSpec = Motion.open()).lineBelow()
            NameRow(R.drawable.ic_archive, name, end, row, value = value) { onShow(name) }
        }
        item {
            Text(
                stringResource(R.string.passwords_about),
                Modifier.animateItem(placementSpec = Motion.open()).padding(Space.l),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
