package com.cleanzip.app.folders

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.cleanzip.app.ui.RowInk
import com.cleanzip.app.ui.rowInk
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion

/** What was just made is green, until the next touch. */
@Composable
internal fun FreshOr(
    isFresh: Boolean,
    modifier: Modifier,
    row: @Composable (RowInk) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val usual = rowInk()
    val back by animateColorAsState(
        if (isFresh) colors.tertiaryContainer else colors.background,
        Motion.calm(),
        label = "fresh",
    )
    val ink =
        if (isFresh) RowInk(colors.onSurface, colors.tertiary, colors.tertiary, colors.background) else usual
    Box(modifier.background(back, RoundedCornerShape(Corner.card))) { row(ink) }
}
