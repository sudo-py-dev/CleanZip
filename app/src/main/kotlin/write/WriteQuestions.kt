package com.cleanfolder.app.write

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Doubt
import com.cleanfolder.app.desk.Goal
import com.cleanfolder.app.desk.Written
import com.cleanfolder.app.ui.Ask
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.short

class DoubtActions(
    val onGo: () -> Unit = {},
    val onCopy: () -> Unit = {},
    val onGiveUp: () -> Unit = {},
    val onStay: () -> Unit = {},
)

/** What has to be known before a text is saved or left. */
@Composable
fun DoubtDialog(
    written: Written,
    doubt: Doubt,
    actions: DoubtActions,
) {
    val name = short(written.goal.name)
    val around =
        (written.goal as? Goal.InArchive)
            ?.archive
            ?.name
            ?.let(::short)
            .orEmpty()
    val (title, about, go) =
        when (doubt) {
            Doubt.LEAVING -> Triple(R.string.save_first, stringResource(R.string.save_first_about, name), R.string.save)
            Doubt.CHANGED ->
                Triple(
                    R.string.was_changed,
                    stringResource(R.string.was_changed_about),
                    R.string.save_anyway,
                )
            Doubt.LETTERS -> Triple(R.string.new_letters, stringResource(R.string.new_letters_about), R.string.save)
            Doubt.ARCHIVE ->
                Triple(
                    R.string.save_inside,
                    stringResource(R.string.save_inside_about, around),
                    R.string.save,
                )
            Doubt.COPY -> Triple(R.string.save_copy, stringResource(R.string.save_beside, around), R.string.save_copy)
        }
    val icon = if (doubt == Doubt.CHANGED) R.drawable.ic_warning else R.drawable.ic_edit
    val more = doubt == Doubt.LEAVING || doubt == Doubt.CHANGED || doubt == Doubt.ARCHIVE
    Ask(icon, stringResource(title), actions.onStay, {
        // Three answers stand one below the other
        Column(horizontalAlignment = Alignment.End) {
            QuietButton(stringResource(go), actions.onGo)
            if (doubt == Doubt.LEAVING) QuietButton(stringResource(R.string.do_not_save), actions.onGiveUp)
            if (more && doubt != Doubt.LEAVING) QuietButton(stringResource(R.string.save_copy), actions.onCopy)
            if (more) QuietButton(stringResource(R.string.cancel), actions.onStay)
        }
    }, if (more) null else ({ QuietButton(stringResource(R.string.cancel), actions.onStay) })) { Text(about) }
}

/** The address can be read before anything opens. */
@Composable
fun LinkDialog(
    link: String,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) = Ask(
    R.drawable.ic_link,
    stringResource(R.string.open_link),
    onClose,
    { QuietButton(stringResource(R.string.open), onOpen) },
    { QuietButton(stringResource(R.string.cancel), onClose) },
) { Text(link.take(MOST)) }

private const val MOST = 300
