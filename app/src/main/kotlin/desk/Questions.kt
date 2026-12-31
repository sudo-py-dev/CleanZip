package com.cleanzip.app.desk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.engine.Answer
import com.cleanzip.app.engine.Choice
import com.cleanzip.app.ui.PasswordField
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.TickRow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

class QuestionActions(
    /** What was typed, and if it is to be kept. */
    val onPassword: (String, Boolean) -> Unit = { _, _ -> },
    /** Takes the password that was kept. Null: there is none. */
    val onSaved: (() -> Unit)? = null,
    /** Only a phone with a lock of its own keeps passwords. */
    val canKeep: Boolean = false,
    val onHuge: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onLeave: () -> Unit = {},
)

@Composable
fun QuestionDialog(
    question: Question,
    actions: QuestionActions,
) = when (question) {
    is Question.Password -> PasswordDialog(question.wasWrong, actions)
    is Question.SameName -> SameNameDialog(question, actions.onStop)
    is Question.Change -> ChangeDialog(question, actions.onLeave)
    is Question.Delete -> DeleteDialog(question, actions.onLeave)
    is Question.Huge ->
        AlertDialog(
            onDismissRequest = actions.onLeave,
            title = { Text(stringResource(R.string.huge)) },
            text = { Text(stringResource(R.string.huge_about, sizeText(question.size))) },
            confirmButton = { QuietButton(stringResource(R.string.extract), actions.onHuge) },
            dismissButton = { QuietButton(stringResource(R.string.cancel), actions.onLeave) },
            shape = RoundedCornerShape(Corner.sheet),
        )
}

@Composable
private fun ChangeDialog(
    question: Question.Change,
    onLeave: () -> Unit,
) {
    val count = question.deletes
    val isDeleting = count > 0
    val button = if (question.isCopy) R.string.make_copy else R.string.delete
    AlertDialog(
        onDismissRequest = onLeave,
        title = {
            Text(
                when {
                    question.isCopy -> stringResource(R.string.copy_title)
                    else -> pluralStringResource(R.plurals.delete_title, count, count)
                },
            )
        },
        text = {
            Text(
                stringResource(
                    when {
                        !question.isCopy -> R.string.delete_about
                        isDeleting -> R.string.copy_without
                        else -> R.string.copy_with
                    },
                    together(question.name),
                ),
            )
        },
        confirmButton = { QuietButton(stringResource(button), question.go) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onLeave) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}

@Composable
private fun PasswordDialog(
    wasWrong: Boolean,
    actions: QuestionActions,
) {
    val typed = remember { TextFieldState() } // a password is never saved with the screen
    val focus = remember { FocusRequester() }
    var keeps by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    val send = { if (typed.text.isNotEmpty()) actions.onPassword(typed.text.toString(), keeps) }
    val onSaved = actions.onSaved.takeIf { !wasWrong }
    LaunchedEffect(Unit) { if (onSaved == null) focus.requestFocus() else onSaved() }
    AlertDialog(
        onDismissRequest = actions.onLeave,
        title = { Text(stringResource(R.string.is_locked)) },
        text = {
            val error = if (wasWrong) stringResource(R.string.wrong_password) else null
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PasswordField(typed, error, wasWrong, send, Modifier.focusRequester(focus))
                if (actions.canKeep) {
                    TickRow(stringResource(R.string.remember_password), keeps, inset = Space.none) {
                        keeps =
                            it
                    }
                }
                if (onSaved != null) {
                    QuietButton(stringResource(R.string.use_saved), onSaved, icon = R.drawable.ic_key)
                }
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.unlock), send) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), actions.onLeave) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}

/** A touch beside it does nothing: a file of the person is at stake, so they have to choose. */
@Composable
private fun SameNameDialog(
    question: Question.SameName,
    onStop: () -> Unit,
) {
    var isForAll by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.same_name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.same_name_about, together(question.name)))
                TickRow(stringResource(R.string.same_for_all), isForAll, inset = Space.none) { isForAll = it }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                listOf(
                    Choice.KEEP_BOTH to R.string.keep_both,
                    Choice.REPLACE to R.string.replace,
                    Choice.SKIP to R.string.skip,
                ).forEach { (choice, text) ->
                    QuietButton(stringResource(text), { question.answer(Answer(choice, isForAll)) })
                }
                QuietButton(stringResource(R.string.stop), onStop)
            }
        },
        shape = RoundedCornerShape(Corner.sheet),
    )
}

/** Files of the phone. Nothing brings them back, so it says how many. */
@Composable
private fun DeleteDialog(
    question: Question.Delete,
    onLeave: () -> Unit,
) {
    val count = question.count
    val title =
        if (count == 1) {
            stringResource(R.string.delete_one, together(question.name))
        } else {
            pluralStringResource(R.plurals.delete_items, count, count)
        }
    val about = if (question.hasFolders) R.string.delete_with_folders else R.string.delete_from_phone
    AlertDialog(
        onDismissRequest = onLeave,
        title = { Text(title) },
        text = { Text(stringResource(about)) },
        confirmButton = { QuietButton(stringResource(R.string.delete), question.go) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onLeave) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}
