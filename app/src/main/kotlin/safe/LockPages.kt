package com.cleanfolder.app.safe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Guarded
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.engine.SafeLock
import com.cleanfolder.app.ui.BigIcon
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.LineField
import com.cleanfolder.app.ui.MainButton
import com.cleanfolder.app.ui.OnCircle
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.PasswordField
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.theme.Space

class LockActions(
    val onUnlock: (String) -> Unit = {},
    val onFinger: () -> Unit = {},
    val onForgotten: () -> Unit = {},
    /** What was wrong is written anew. */
    val onWrite: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** It is locked. The finger is the quick way, and the password always works. */
@Composable
fun LockScreen(
    safe: Guarded,
    notice: Notice?,
    actions: LockActions,
) {
    val typed = rememberPassword(actions.onWrite)
    val open = { if (typed.text.isNotEmpty()) actions.onUnlock(typed.text.toString()) }
    Page(
        stringResource(R.string.safe_folder),
        onBack = actions.onBack,
        foot = {
            Buttons {
                if (notice != null) NoticeLine(notice)
                val wrong = stringResource(R.string.wrong_password).takeIf { safe.isWrong }
                PasswordField(typed, wrong, safe.isWrong, open)
                OpenButton(R.string.open, safe.isBusy, typed.text.isNotEmpty(), open)
                QuietButton(stringResource(R.string.forgot_password), actions.onForgotten, Modifier.fillMaxWidth())
            }
        },
    ) { modifier ->
        Centered(modifier) {
            if (safe.hasFinger) {
                val touch = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = actions.onFinger)
                OnCircle(R.drawable.ic_fingerprint, touch, isBig = true)
            } else {
                BigIcon(R.drawable.ic_lock)
            }
            Title(if (safe.hasFinger) R.string.touch_to_open else R.string.safe_is_locked)
            val about = if (safe.hasFinger) R.string.touch_to_open_about else R.string.is_locked_about
            About(stringResource(about))
        }
    }
}

/** The first password of the safe folder, or another one. With [isForgotten] the rescue code comes before it. */
@Composable
fun NewPasswordScreen(
    title: String,
    about: String,
    safe: Guarded,
    notice: Notice?,
    isForgotten: Boolean = false,
    onWrite: () -> Unit,
    onDone: (code: String, password: String) -> Unit,
    onBack: () -> Unit,
) {
    val first = rememberPassword(onWrite)
    val second = rememberPassword(onWrite)
    var code by remember { mutableStateOf("") } // why: Compose keeps it in here, and never saves it
    val isShort = first.text.length < SafeLock.SHORTEST
    val isSame = first.text.contentEquals(second.text)
    val canGo = !isShort && isSame && (!isForgotten || code.isNotBlank())
    val done = { if (canGo) onDone(code, first.text.toString()) }
    Page(
        title,
        onBack = onBack,
        foot = {
            Buttons {
                if (notice != null) NoticeLine(notice)
                OpenButton(R.string.go_on, safe.isBusy, canGo, done)
            }
        },
    ) { modifier ->
        // The fields are as wide as the button below them
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(Space.l),
            Arrangement.spacedBy(Space.l, Alignment.CenterVertically),
            Alignment.CenterHorizontally,
        ) {
            BigIcon(R.drawable.ic_lock)
            About(about)
            if (isForgotten) {
                val wrong = stringResource(R.string.wrong_code).takeIf { safe.isWrong }
                val write = { new: String -> code = new.also { onWrite() } }
                LineField(code, write, stringResource(R.string.rescue_code), hint = wrong, isWrong = safe.isWrong)
            }
            val least = pluralStringResource(R.plurals.least_signs, SafeLock.SHORTEST, SafeLock.SHORTEST)
            PasswordField(first, least, false, done, label = stringResource(R.string.new_password))
            val isOther = second.text.isNotEmpty() && !isSame
            val other = stringResource(R.string.not_the_same).takeIf { isOther }
            PasswordField(second, other, isOther, done, label = stringResource(R.string.password_again))
        }
    }
}

/** The password is tried for a moment, so that guessing it takes for ever. */
@Composable
private fun OpenButton(
    text: Int,
    isBusy: Boolean,
    isReady: Boolean,
    onPress: () -> Unit,
) = MainButton(
    R.drawable.ic_lock,
    stringResource(if (isBusy) R.string.one_moment else text),
    onPress,
    enabled = isReady && !isBusy,
)

/** Only in the memory, and never saved. */
@Composable
private fun rememberPassword(onWrite: () -> Unit): TextFieldState {
    val typed = remember { TextFieldState() }
    LaunchedEffect(typed.text) { if (typed.text.isNotEmpty()) onWrite() }
    return typed
}

@Composable
internal fun Title(text: Int) =
    Text(stringResource(text), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)

@Composable
internal fun About(text: String) =
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
