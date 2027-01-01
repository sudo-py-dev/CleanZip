package com.cleanfolder.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/**
 * A screen: a bar, a middle that can scroll by itself, and what is always near the thumb.
 * [bottom] is for buttons. [foot] is for lines that reach the edges, in its place.
 */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    /** In the place of the arrow back. */
    start: (@Composable () -> Unit)? = null,
    end: (@Composable RowScope.() -> Unit)? = null,
    bottom: (@Composable () -> Unit)? = null,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    /** Another bar in the place of the usual one. */
    bar: (@Composable () -> Unit)? = null,
    /** Long lists reach the edges on a tablet too. */
    isWide: Boolean = false,
    content: @Composable (Modifier) -> Unit,
) = Column(modifier.fillMaxSize()) {
    val back = onBack?.let { leave -> @Composable { BackArrow(leave) } }
    if (bar != null) bar() else Bar(title, start ?: back, end)
    val most = if (isWide) Modifier else Modifier.widthIn(max = Size.contentMax)
    val under: (@Composable ColumnScope.() -> Unit)? = foot ?: bottom?.let { { Buttons(it) } }
    val free = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    val sides = WindowInsets.safeDrawing.only(if (under == null) free else WindowInsetsSides.Horizontal)
    Box(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(sides)
            .arrives(),
        Alignment.TopCenter,
    ) {
        content(most.fillMaxSize())
    }
    if (under == null) return@Column
    Surface(color = MaterialTheme.colorScheme.background) {
        // Makes room for what comes, and never jumps
        val grows = Modifier.fillMaxWidth().animateContentSize(Motion.calm()).aboveBars()
        Column(if (foot == null) grows.risesUp() else grows, content = under)
    }
}

/** With nothing in it there is no strip at all, and the list goes down to the edge. */
@Composable
private fun Modifier.aboveBars(): Modifier {
    val bars = WindowInsets.safeDrawing
    val line = MaterialTheme.colorScheme.outlineVariant
    return drawBehind {
        if (size.height >
            0
        ) {
            drawRect(line, size = size.copy(height = DividerDefaults.Thickness.toPx()))
        }
    }.windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal))
        .layout { measurable, limits ->
            val placed = measurable.measure(limits)
            val below = if (placed.height == 0) 0 else bars.getBottom(this)
            layout(placed.width, placed.height + below) { placed.place(0, 0) }
        }
}

/** For a list that goes behind the bar of Android: its last line can still be pulled above it. */
@Composable
internal fun roomBelow() = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues()

@Composable
private fun BackArrow(onBack: () -> Unit) = LineIcon(Lines.BACK, stringResource(R.string.back), onBack)

/** The usual bar for a page that lies below it. */
@Composable
internal fun PageBar(
    title: String,
    onBack: () -> Unit,
    end: @Composable RowScope.() -> Unit,
) = Bar(title, { BackArrow(onBack) }, end)

/** With big text the title has its own line under the icons, or no word of it could be read. */
@Composable
internal fun Bar(
    title: String,
    start: (@Composable () -> Unit)?,
    end: (@Composable RowScope.() -> Unit)?,
    color: Color = MaterialTheme.colorScheme.background,
) = Surface(color = color) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Column(Modifier.fillMaxWidth().windowInsetsPadding(top)) {
        val isLower = end != null && LocalDensity.current.fontScale >= BIG_TEXT
        Row(
            // The icon itself, not the space to press around it, is on the line of what is below
            Modifier.fillMaxWidth().heightIn(min = Size.bar).padding(horizontal = Space.xs),
            Arrangement.spacedBy(Space.none),
            Alignment.CenterVertically,
        ) {
            start?.invoke()
            if (isLower) {
                Spacer(Modifier.weight(1f))
            } else {
                BarTitle(title, Modifier.weight(1f).padding(start = if (start == null) Space.m else Space.s).arrives())
            }
            end?.invoke(this)
        }
        if (isLower) {
            BarTitle(
                title,
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.l)
                    .padding(bottom = Space.s)
                    .arrives(),
            )
        }
    }
}

@Composable
private fun BarTitle(
    title: String,
    modifier: Modifier,
) = Text(
    title,
    modifier.semantics { heading() },
    autoSize = TextAutoSize.StepBased(SMALLEST, MaterialTheme.typography.titleLarge.fontSize, 1.sp),
    overflow = TextOverflow.Ellipsis,
    maxLines = 2,
    style = MaterialTheme.typography.titleLarge,
)

private val SMALLEST = 16.sp

/** Buttons at the bottom of a page, never wider than a hand can use. */
@Composable
fun ColumnScope.Buttons(buttons: @Composable () -> Unit) =
    Column(
        Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = Size.contentMax)
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = Space.m),
        Arrangement.spacedBy(Space.s),
        Alignment.CenterHorizontally,
    ) { buttons() }

/** Moves the empty space around an icon out of the page, so the icon itself ends on the line of the page. */
fun Modifier.atEdge(
    start: Boolean = false,
    end: Boolean = false,
) = layout { measurable, limits ->
    val space = EMPTY_AROUND_ICON.roundToPx()
    val more = (if (start) space else 0) + (if (end) space else 0)
    val placed = measurable.measure(limits.offset(horizontal = more))
    layout((placed.width - more).coerceAtLeast(0), placed.height) { placed.placeRelative(if (start) -space else 0, 0) }
}

private val EMPTY_AROUND_ICON = (Size.touchMin - Size.icon) / 2
