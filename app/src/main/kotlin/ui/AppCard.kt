package com.cleanzip.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** Things that belong together, from edge to edge, with a line under them. */
@Composable
fun AppCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().lineBelow().padding(Space.l), Arrangement.spacedBy(Space.m), content = content)

@Composable
fun Modifier.lineBelow(): Modifier {
    val color = MaterialTheme.colorScheme.outlineVariant
    return drawBehind {
        val at = size.height - Size.line.toPx() / 2
        drawLine(color, Offset(0f, at), Offset(size.width, at), Size.line.toPx())
    }
}
