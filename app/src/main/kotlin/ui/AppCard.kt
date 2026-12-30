package com.cleanzip.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Space

/** Things that belong together. */
@Composable
fun AppCard(content: @Composable ColumnScope.() -> Unit) =
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(Corner.card), MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.m), content = content)
    }
