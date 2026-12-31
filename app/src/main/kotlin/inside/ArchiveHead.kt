package com.cleanzip.app.inside

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.R
import com.cleanzip.app.desk.Inside
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.engine.Names
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together
import java.util.Locale
import com.cleanzip.app.files.Space as Room

/** What comes out of the archive now: all of it, or what is chosen. */
internal fun Inside.sizeOut(chosen: Set<Int>) =
    if (chosen.isEmpty()) contents.size else contents.files.sumOf { if (it.index in chosen) it.size ?: 0 else 0 }

/** The bar of what comes out grows from the size of the archive, and follows what is chosen. */
@Composable
internal fun growthOf(
    inside: Inside,
    chosen: Set<Int>,
): Animatable<Float, AnimationVector1D> {
    val goal = partOf(inside.sizeOut(chosen), inside)
    val part = remember { Animatable(partOf(inside.contents.weight, inside)) }
    LaunchedEffect(goal) { part.animateTo(goal, Motion.soft()) }
    return part
}

/** Of the longer one of the two bars. */
private fun partOf(
    size: Long,
    inside: Inside,
) = size / maxOf(inside.contents.weight, inside.contents.size, 1).toFloat()

/** Only this makes an archive different from a folder: how big it is now, how big it becomes, and if there is room. */
@Composable
internal fun ArchiveHead(
    opened: Opened,
    inside: Inside,
    room: Room?,
    growth: () -> Float,
) = Column(
    Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .lineBelow()
        .padding(Space.l, Space.m),
    Arrangement.spacedBy(Space.xs),
) {
    val now = inside.contents.weight
    val out = inside.sizeOut(opened.chosen)
    val said = stringResource(R.string.sizes, sizeText(now), sizeText(out))
    val colors = MaterialTheme.colorScheme
    val both =
        listOf(
            Weight(stringResource(R.string.size_now), now, colors.primary) { partOf(now, inside) },
            Weight(stringResource(R.string.size_extracted), out, colors.tertiary, growth),
        )
    Weights(both, Modifier.clearAndSetSemantics { contentDescription = said })
    val files = inside.contents.files.size
    val facts = listOf(together(kindOf(opened.item.name)), pluralStringResource(R.plurals.files, files, files))
    Text(
        facts.joinToString(DOT) + if (room == null) "" else DOT + roomText(out, room),
        color = if (room != null && out > room.free) colors.error else colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    inside.contents.missing?.let {
        Text(
            stringResource(R.string.missing_part, short(it)),
            color = colors.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The ending says it: RAR, or TAR.GZ. */
private fun kindOf(name: String) = Names.endingOf(Names.whole(name)).trim('.').uppercase(Locale.ROOT)

private val Room.free get() = all - used

@Composable
private fun roomText(
    size: Long,
    room: Room,
) = stringResource(if (size > room.free) R.string.does_not_fit else R.string.it_fits, sizeText(room.free))

private class Weight(
    val name: String,
    val size: Long,
    val color: Color,
    val part: () -> Float,
)

/** The bars begin at the same place and have one measure. With big text they need the whole width. */
@Composable
private fun Weights(
    both: List<Weight>,
    modifier: Modifier,
) {
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        return Column(modifier, Arrangement.spacedBy(Space.xs)) {
            both.forEach {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Name(it.name)
                    Amount(it.size)
                }
                Bar(it)
            }
        }
    }
    Row(modifier, Arrangement.spacedBy(Space.m)) {
        Lines(both) { Name(it.name) }
        Lines(both, Modifier.weight(1f)) { Bar(it) }
        Lines(both, side = Alignment.End) { Amount(it.size) }
    }
}

/** All lines are as high as their text, so the three columns stand side by side. */
@Composable
private fun Lines(
    both: List<Weight>,
    modifier: Modifier = Modifier,
    side: Alignment.Horizontal = Alignment.Start,
    line: @Composable (Weight) -> Unit,
) = Column(modifier, Arrangement.spacedBy(Space.xs), side) {
    val text = MaterialTheme.typography.bodyMedium
    val high = with(LocalDensity.current) { text.lineHeight.toDp() }
    both.forEach { Box(Modifier.height(high), Alignment.Center) { line(it) } }
}

@Composable
private fun Name(text: String) = Text(text, maxLines = 1, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Amount(size: Long) = Text(sizeText(size), maxLines = 1, style = MaterialTheme.typography.titleSmall)

/** Never shorter than it is high, or a small one would not be seen. */
@Composable
private fun Bar(weight: Weight) =
    Box(
        Modifier.fillMaxWidth().height(Size.fillBar).clip(CircleShape).drawBehind {
            val wide = (size.width * weight.part()).coerceIn(size.height, size.width)
            val start = if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f
            drawRoundRect(weight.color, Offset(start, 0f), size.copy(width = wide), CornerRadius(size.height / 2))
        },
    )

private const val DOT = " \u00B7 "
