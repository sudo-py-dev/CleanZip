package com.cleanfolder.app.view

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.ui.KindIcon
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** All of the folder in a row. The one that is shown grows, and is always in the middle. */
@Composable
internal fun Shots(
    items: List<Item>,
    at: Int,
    onTurn: (Int) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val list = rememberLazyListState(at)
    LaunchedEffect(at) { list.animateScrollToItem(at) }
    LazyRow(
        Modifier.height(Size.shotNow),
        list,
        PaddingValues(horizontal = (maxWidth - Size.shotNow) / 2),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(items, key = { _, item -> item.file.path }) { index, item ->
            Shot(item, index == at, Modifier.animateItem()) { onTurn(index) }
        }
    }
}

@Composable
private fun Shot(
    item: Item,
    isNow: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val size by animateDpAsState(if (isNow) Size.shotNow else Size.shot, Motion.soft(), label = "size")
    val light = animateFloatAsState(if (isNow) 1f else QUIET, Motion.calm(), label = "light")
    val shape = RoundedCornerShape(Corner.preview)
    val face = faceOf(item.file.name, item.file)
    Box(
        modifier
            .size(size)
            .graphicsLayer { alpha = light.value }
            .clip(shape)
            .then(if (isNow) Modifier.border(BorderStroke(Space.hair, KindColors.onShade), shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                selected = isNow
                contentDescription = item.file.name
            },
        Alignment.Center,
    ) {
        if (face?.isPreview == true) {
            val picture = remember(face) { face.picture.asImageBitmap() }
            Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            KindIcon(item.kind)
        }
    }
}

private const val QUIET = 0.6f
