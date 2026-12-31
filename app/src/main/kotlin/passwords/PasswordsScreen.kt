package com.cleanzip.app.passwords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowsCard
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
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(vertical = Space.s),
        Arrangement.spacedBy(Space.m),
    ) {
        RowsCard {
            names.forEach { name ->
                val remove = stringResource(R.string.remove, together(name))
                val value =
                    if (shown?.name == name) {
                        shown.text?.let(::together) ?: stringResource(R.string.cannot_open_password)
                    } else {
                        stringResource(R.string.touch_to_show)
                    }
                val end = @Composable { IconAction(R.drawable.ic_delete, remove) { onRemove(name) } }
                PressRow(R.drawable.ic_archive, together(name), value = value, control = end) { onShow(name) }
            }
        }
        Text(
            stringResource(R.string.passwords_about),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
