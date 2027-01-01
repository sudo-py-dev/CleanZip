package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.flow.drop

/** The round field of every search, and the place of it in a bar. */
@Composable
private fun Pill(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) = Surface(modifier.fillMaxWidth(), CircleShape, MaterialTheme.colorScheme.surfaceContainer) {
    Row(
        Modifier.heightIn(min = Size.touchMin),
        Arrangement.Start,
        Alignment.CenterVertically,
        content,
    )
}

/** In the place of the bar. The main screen and the search have it at the same point, so it seems to stay. */
@Composable
fun PillBar(
    modifier: Modifier = Modifier,
    /** As far as the list below it. */
    isWide: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Box(Modifier.fillMaxWidth().windowInsetsPadding(top), Alignment.TopCenter) {
        Pill(
            Modifier
                .widthIn(
                    max = if (isWide) Dp.Infinity else Size.contentMax,
                ).padding(Space.l, Space.s)
                .then(modifier),
            content,
        )
    }
}

/** The bar of a page that searches. [hint] says where. */
@Composable
fun SearchBar(
    text: String,
    hint: String,
    onType: (String) -> Unit,
    onBack: () -> Unit,
) = PillBar(isWide = true) {
    Box(Modifier.padding(start = Space.xs)) { LineIcon(Lines.BACK, stringResource(R.string.back), onBack) }
    Typing(text, hint, onType)
}

/** Below the bar of an open text. Its cross takes the word away, and then the field. */
@Composable
fun SearchField(
    text: String,
    hint: String,
    onType: (String) -> Unit,
    onClose: () -> Unit,
) = Pill { Typing(text, hint, onType, onClose) }

/** At the start of a field that has no arrow there. */
@Composable
fun SearchSign() =
    Box(Modifier.padding(start = Space.l, end = Space.m)) {
        PlainIcon(R.drawable.ic_search, MaterialTheme.colorScheme.onSurfaceVariant)
    }

/** The keyboard is there at once, unless something is already written. */
@Composable
private fun RowScope.Typing(
    text: String,
    hint: String,
    onType: (String) -> Unit,
    /** Null: another button closes it. */
    onClose: (() -> Unit)? = null,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    val field = remember { TextFieldState(text) } // not saved with the screen: it can be a private name
    val tell by rememberUpdatedState(onType)
    LaunchedEffect(field) { snapshotFlow { field.text.toString() }.drop(1).collect { tell(it) } }
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        field,
        Modifier.weight(1f).focusRequester(focus),
        textStyle = style.copy(color = colors.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { keyboard?.hide() },
        cursorBrush = SolidColor(colors.secondary),
        decorator = { line ->
            Row(Modifier.heightIn(min = Size.touchMin), verticalAlignment = Alignment.CenterVertically) {
                if (onClose != null) SearchSign()
                Box(contentAlignment = Alignment.CenterStart) {
                    if (field.text.isEmpty()) SearchHint(hint)
                    line()
                }
            }
        },
    )
    val isEmpty = field.text.isEmpty()
    if (isEmpty && onClose == null) return
    Box(Modifier.padding(end = Space.xs)) {
        val name = stringResource(if (isEmpty) R.string.close_search else R.string.clear)
        IconAction(R.drawable.ic_close, name) { if (isEmpty) onClose?.invoke() else field.clearText() }
    }
}

/** Where it searches, on one line whatever the size of the letters. */
@Composable
fun SearchHint(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    modifier,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    overflow = TextOverflow.Ellipsis,
    maxLines = 1,
    style = MaterialTheme.typography.bodyLarge,
)
