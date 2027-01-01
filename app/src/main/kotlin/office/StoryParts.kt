package com.cleanfolder.app.office

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.write.OnItsSide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One thing of a text, as wide as the screen. */
@Composable
internal fun StoryPart(
    part: Part,
    look: StoryLook,
    /** All pieces of one table move to the side together. */
    side: ScrollState,
    room: Dp,
    isTight: Boolean = false,
) = when (part) {
    is Part.Line -> OnSide(part.isRtl, part.text) { StoryLine(part, look, isTight) }
    is Part.Table -> OnSide(part.isRtl, "") { StoryTable(part, look, side, room) }
    is Part.Shot -> StoryShot(part, look)
}

/** The file says from which side it is read, or else its words do. */
@Composable
private fun OnSide(
    isRtl: Boolean?,
    words: String,
    content: @Composable () -> Unit,
) {
    if (isRtl == null) return OnItsSide(words, content)
    val side = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides side, content = content)
}

/** As wide as the screen, or wider and then it moves to the side, so that no column is too narrow for a word. */
@Composable
private fun StoryTable(
    table: Part.Table,
    look: StoryLook,
    side: ScrollState,
    room: Dp,
) {
    val all = table.widths.sum().coerceAtLeast(1f)
    val least = NARROWEST.dp * look.near
    val wide = maxOf(room, least * table.widths.size)
    val columns = table.widths.map { (wide * (it / all)).coerceAtLeast(least * SMALLEST) }
    Column(Modifier.horizontalScroll(side).border(Size.line, Color(look.ink.line))) {
        table.rows.forEach { row -> StoryRow(row, columns, look) }
    }
}

@Composable
private fun StoryRow(
    row: List<Cell>,
    columns: List<Dp>,
    look: StoryLook,
) = Row(Modifier.height(IntrinsicSize.Min)) {
    val starts = row.runningFold(0) { at, cell -> at + cell.span }
    row.forEachIndexed { at, cell ->
        val wide = columns.drop(starts[at]).take(cell.span).fold(0.dp) { sum, it -> sum + it }
        Column(
            Modifier
                .width(wide)
                .fillMaxHeight()
                .background(cell.back?.let { Color(look.ink.of(it)) } ?: Color.Transparent)
                .border(Size.line, Color(look.ink.line))
                .padding(Space.s, Space.xs),
            Arrangement.spacedBy(Space.xs),
        ) {
            cell.parts.forEach { part ->
                // A table in a table has its own way to the side
                StoryPart(part, look, rememberScrollState(), wide - Space.s * 2, isTight = true)
            }
        }
    }
}

/** Its place is there before it is read, so nothing jumps. */
@Composable
private fun StoryShot(
    shot: Part.Shot,
    look: StoryLook,
) = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    val picture by produceState<Seen>(Seen.Waits, shot.way) {
        value = withContext(Dispatchers.IO) { look.pictures.get(shot.way) }?.let { Seen.Done(it) } ?: Seen.Broken
    }
    val now = picture
    val (wide, high) = shot.width to shot.height
    val known = if (wide != null && high != null && wide > 0 && high > 0) wide / high else null
    val shape = known ?: (now as? Seen.Done)?.let { it.picture.width / it.picture.height.toFloat() }
    val most = (wide ?: (now as? Seen.Done)?.picture?.width?.toFloat() ?: 0f) * DOTS * look.near
    if (now == Seen.Broken) {
        return@Box Icon(
            painterResource(R.drawable.ic_image),
            stringResource(R.string.no_photo),
            tint = Color(look.ink.quiet),
        )
    }
    val place =
        if (shape ==
            null
        ) {
            Modifier.height(Size.picture)
        } else {
            Modifier.widthIn(max = most.dp).fillMaxWidth().aspectRatio(shape)
        }
    Box(place) {
        if (now is Seen.Done) Image(now.picture.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(shape ?: 1f))
    }
}

private sealed interface Seen {
    data object Waits : Seen

    data object Broken : Seen

    class Done(
        val picture: Bitmap,
    ) : Seen
}

private const val NARROWEST = 84
private const val SMALLEST = 0.75f

/** So many dots of a screen are in a point. */
private const val DOTS = 1.33f
