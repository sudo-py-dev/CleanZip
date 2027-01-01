package com.cleanfolder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Space

/** Things that belong together. */
@Composable
fun AppCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(Space.l, Space.m), Arrangement.spacedBy(Space.m), content = content)

/** A quiet line of text between other lines. */
@Composable
fun Hint(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    modifier.fillMaxWidth().padding(Space.l, Space.s),
    MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium,
)

/** The one soft card on top of a page: what it is about, and how big that is. */
@Composable
fun Modifier.softCard() =
    fillMaxWidth()
        .padding(Space.l, Space.s)
        .clip(RoundedCornerShape(Corner.card))
        .background(MaterialTheme.colorScheme.surfaceContainer)
