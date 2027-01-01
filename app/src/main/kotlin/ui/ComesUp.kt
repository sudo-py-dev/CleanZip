package com.cleanfolder.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.cleanfolder.app.ui.theme.Motion

/** The foot of a page that is there only while there is something to do. Null: it goes down, with its last words. */
@Composable
fun <T : Any> ColumnScope.ComesUp(
    thing: T?,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    var last by remember { mutableStateOf(thing) } // why: what was in it is still seen while it goes
    if (thing != null) last = thing
    AnimatedVisibility(
        thing != null,
        enter = expandVertically(Motion.soft(), Alignment.Top),
        exit = shrinkVertically(Motion.calm(), Alignment.Top),
    ) { Column { last?.let { content(it) } } }
}
