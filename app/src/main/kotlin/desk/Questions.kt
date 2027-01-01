package com.cleanfolder.app.desk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.ui.Ask
import com.cleanfolder.app.ui.PasswordField
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.TickRow
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Space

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
    is Question.Delete -> DeleteSheet(question, actions.onLeave)
    is Question.Huge ->
        Ask(
            R.drawable.ic_warning,
            stringResource(R.string.huge),
            actions.onLeave,
            { QuietButton(stringResource(R.string.go_on), actions.onHuge) },
            { Cancel(actions.onLeave) },
        ) { Text(stringResource(R.string.huge_about, sizeText(question.size))) }
}

@Composable
private fun Cancel(onLeave: () -> Unit) = QuietButton(stringResource(R.string.cancel), onLeave)

@Composable
private fun ChangeDialog(
    question: Question.Change,
    onLeave: () -> Unit,
) = Ask(
    R.drawable.ic_copy,
    stringResource(R.string.copy_title),
    onLeave,
    { QuietButton(stringResource(R.string.make_copy), question.go) },
    { Cancel(onLeave) },
) {
    val about = if (question.isDeleting) R.string.copy_without else R.string.copy_with
    Text(stringResource(about, short(question.name)))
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
    Ask(
        R.drawable.ic_lock,
        stringResource(R.string.is_locked),
        actions.onLeave,
        { QuietButton(stringResource(R.string.unlock), send) },
        { Cancel(actions.onLeave) },
    ) {
        val error = if (wasWrong) stringResource(R.string.wrong_password) else null
        Column(Modifier.verticalScroll(rememberScrollState())) {
            PasswordField(typed, error, wasWrong, send, Modifier.focusRequester(focus), hasLock = false)
            if (actions.canKeep) {
                TickRow(stringResource(R.string.remember_password), keeps, inset = Space.none) { keeps = it }
            }
            if (onSaved != null) {
                QuietButton(stringResource(R.string.use_saved), onSaved, icon = R.drawable.ic_key)
            }
        }
    }
}

/** A touch beside it does nothing: a file of the person is at stake, so they have to choose. */
@Composable
private fun SameNameDialog(
    question: Question.SameName,
    onStop: () -> Unit,
) {
    var isForAll by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    val answers = @Composable {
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
    }
    Ask(R.drawable.ic_file, stringResource(R.string.same_name), {}, answers) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(stringResource(R.string.same_name_about, short(question.name)))
            TickRow(stringResource(R.string.same_for_all), isForAll, inset = Space.none) { isForAll = it }
        }
    }
}
