package com.cleanfolder.app.safe

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.BigIcon
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.MainButton
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.TickRow
import com.cleanfolder.app.ui.softCard
import com.cleanfolder.app.ui.theme.Space

private const val GROUPS_IN_LINE = 3

/** The rescue code, this one time. It opens the safe folder only after the person says that it is written down. */
@Composable
fun CodeScreen(
    code: String,
    onWritten: () -> Unit,
    onBack: () -> Unit,
) {
    var isWritten by remember { mutableStateOf(false) } // why: Compose keeps the tick in here
    Page(
        stringResource(R.string.rescue_code),
        onBack = onBack,
        foot = {
            Buttons {
                TickRow(stringResource(R.string.code_written), isWritten, inset = Space.none) { isWritten = it }
                MainButton(R.drawable.ic_check, stringResource(R.string.done), onWritten, enabled = isWritten)
            }
        },
    ) { modifier ->
        Centered(modifier) {
            BigIcon(R.drawable.ic_key)
            Title(R.string.write_it_down)
            About(stringResource(R.string.write_it_down_about))
            Box(Modifier.softCard().padding(Space.l), Alignment.Center) {
                val lines = code.split('-').chunked(GROUPS_IN_LINE).joinToString("\n") { it.joinToString("-") }
                Text(
                    lines,
                    textAlign = TextAlign.Center,
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            textDirection = TextDirection.Ltr,
                        ),
                )
            }
        }
    }
}
