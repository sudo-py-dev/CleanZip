package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** News and licenses are in English, also in a Hebrew app. The lines are read from the left, and stay at the start. */
@Composable
fun EnglishText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left
    Text(text, modifier, style = style.copy(textAlign = side, textDirection = TextDirection.Ltr))
}

/** One thing that is new in a version. */
@Composable
fun NewPoint(text: String) =
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        val colors = MaterialTheme.colorScheme
        Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.secondary) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(Size.icon).padding(Space.xs))
        }
        EnglishText(text, Modifier.weight(1f), MaterialTheme.typography.bodyLarge)
    }
