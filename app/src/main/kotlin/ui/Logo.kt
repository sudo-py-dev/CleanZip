package com.cleanfolder.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.cleanfolder.app.R

/** An icon of Android is drawn bigger than what is seen of it. */
private const val HIDDEN_PART = 108 / 72f
private const val ROUND = 23 // percent, so it looks the same in every size

/** The icon of the app. */
@Composable
fun Logo(
    size: Dp,
    modifier: Modifier = Modifier,
) = Box(modifier.popsIn().size(size).clip(RoundedCornerShape(ROUND)), Alignment.Center) {
    val whole = Modifier.requiredSize(size * HIDDEN_PART)
    Image(painterResource(R.drawable.ic_launcher_background), null, whole)
    Image(painterResource(R.drawable.ic_launcher_foreground), null, whole)
}
