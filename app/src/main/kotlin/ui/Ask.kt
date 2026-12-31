package com.cleanzip.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size

/** Every question of the app. The icon says what it is about before a word is read. */
@Composable
fun Ask(
    @DrawableRes icon: Int,
    title: String,
    onClose: () -> Unit,
    confirm: @Composable () -> Unit,
    dismiss: (@Composable () -> Unit)? = null,
    /** Something is lost for ever. */
    isGrave: Boolean = false,
    content: @Composable () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    confirmButton = confirm,
    modifier = Modifier.popsIn(from = NEARLY),
    dismissButton = dismiss,
    icon =
        if (hasRoom()) {
            { OnCircle(icon, Modifier.popsIn(), MaterialTheme.colorScheme.run { if (isGrave) error else secondary }) }
        } else {
            null
        },
    title = { Text(title, textAlign = TextAlign.Center) },
    text = content,
    shape = RoundedCornerShape(Corner.sheet),
)

/** On a low screen the choices need the place of the icon. */
@Composable
private fun hasRoom() = LocalWindowInfo.current.containerDpSize.height >= Size.roomy

private const val NEARLY = 0.9f
