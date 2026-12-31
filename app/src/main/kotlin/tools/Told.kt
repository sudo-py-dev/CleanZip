package com.cleanzip.app.tools

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.R
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.engine.Speed
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.numberText
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together
import kotlin.math.abs
import kotlin.math.roundToInt

/** Under the print: first what it does, at the end what it found. */
@Composable
internal fun Told(
    measured: Measured,
    open: State<Float>,
) {
    val speed = measured.speed
    if (measured.isRunning) return
    if (speed == null) return Before(measured, open)
    val isTold = remember { MutableTransitionState(false) }.apply { targetState = true }
    val out = rememberTransition(isTold, label = "told").animateFloat({ Motion.scene() }) { if (it) 1f else 0f }
    Column {
        Result(0, out, R.drawable.ic_compress, stringResource(R.string.compress), bigText(speed.compress)) {
            Value(stringResource(R.string.in_a_second, sizeText(speed.compress)))
        }
        Result(1, out, R.drawable.ic_extract, stringResource(R.string.extract), bigText(speed.extract)) {
            Value(stringResource(R.string.in_a_second, sizeText(speed.extract)))
        }
        val last = measured.last ?: return
        Result(2, out, R.drawable.ic_history, stringResource(R.string.last_time), changeText(speed, last)) {
            Value(pointsText(last))
        }
    }
}

@Composable
private fun Before(
    measured: Measured,
    open: State<Float>,
) = Column(
    Modifier
        .graphicsLayer { alpha = (1 - open.value * 4).coerceIn(0f, 1f) }
        .fillMaxWidth()
        .padding(horizontal = Space.l, vertical = Space.xl),
    Arrangement.spacedBy(Space.l),
    Alignment.CenterHorizontally,
) {
    val colors = MaterialTheme.colorScheme
    Icon(painterResource(R.drawable.ic_speed), null, Modifier.size(Size.logo), colors.secondary)
    Text(
        stringResource(if (measured.hasFailed) R.string.benchmark_failed else R.string.benchmark_about),
        color = if (measured.hasFailed) colors.error else colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
    val last = measured.last
    if (last != null) {
        Text(
            "${stringResource(R.string.last_time)}: ${pointsText(last)}",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** One line of the result. The lines rise one after the other. */
@Composable
private fun Result(
    n: Int,
    out: State<Float>,
    @DrawableRes icon: Int,
    title: String,
    about: String,
    value: @Composable () -> Unit,
) {
    val isLower = LocalDensity.current.fontScale >= BIG_TEXT
    Row(
        Modifier
            .graphicsLayer {
                val now = out.value * (1 + n * LATER) - n * LATER
                alpha = now.coerceIn(0f, 1f)
                translationY = (1 - now) * Size.badge.toPx()
            }.fillMaxWidth()
            .lineBelow()
            .heightIn(min = Size.row)
            .padding(horizontal = Space.l, vertical = Space.s),
        Arrangement.spacedBy(Space.l),
        Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(Size.icon), MaterialTheme.colorScheme.secondary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (isLower) value()
        }
        if (!isLower) value()
    }
}

@Composable
private fun Value(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
private fun pointsText(speed: Speed) =
    pluralStringResource(R.plurals.points_then, speed.points, numberText(speed.points.toFloat(), isWhole = true))

/** What the speed means: how long 1 GB takes. */
@Composable
private fun bigText(speed: Long): String {
    val seconds = (GIGA / speed.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
    if (seconds < 100) return pluralStringResource(R.plurals.big_in_seconds, seconds, seconds)
    val minutes = (seconds / 60f).roundToInt()
    return pluralStringResource(R.plurals.big_in_minutes, minutes, minutes)
}

@Composable
private fun changeText(
    now: Speed,
    last: Speed,
): String {
    val percent = ((now.points / last.points.coerceAtLeast(1).toFloat() - 1) * 100).roundToInt()
    if (percent == 0) return stringResource(R.string.as_fast_now)
    val text = if (percent > 0) R.string.faster_now else R.string.slower_now
    return stringResource(text, together(stringResource(R.string.percent, abs(percent))))
}

private const val GIGA = 1e9f
private const val LATER = 0.3f
