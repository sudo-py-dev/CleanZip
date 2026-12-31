package com.cleanzip.app.live

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Work
import com.cleanzip.app.ui.gliding
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import androidx.compose.ui.geometry.Size as Area

/** The tool that was pressed, grown up: how far the work is, and then a check mark. */
@Composable
internal fun Ring(
    work: Work,
    isDone: Boolean,
) = Box(Modifier.size(Size.ring), Alignment.Center) {
    val colors = MaterialTheme.colorScheme
    val part = gliding(if (isDone) 1f else work.part)
    val done = animateFloatAsState(if (isDone) 1f else 0f, Motion.scene(), label = "done")
    val color = if (isDone) KindColors.picture else colors.primary
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(colors.onPrimary)
        val line = Stroke(Space.s.toPx(), cap = StrokeCap.Round)
        val around = size.minDimension / 2 - Space.m.toPx()
        drawCircle(colors.primary.copy(alpha = GLASS), around, style = line)
        val corner = Offset(center.x - around, center.y - around)
        val box =
            Area(around * 2, around * 2)
        if (part.value > 0f) drawArc(color, -90f, 360f * part.value, false, corner, box, style = line)
    }
    if (isDone) {
        val pop =
            Modifier.graphicsLayer {
                scaleX = done.value
                scaleY = done.value
            }
        Icon(painterResource(R.drawable.ic_check), stringResource(R.string.done), pop.size(Size.badge), color)
    } else if (work.isWaiting) {
        Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(Size.badge), colors.primary)
    } else {
        val percent by part
        Text(
            stringResource(R.string.percent, (percent * 100).toInt()),
            Modifier.padding(horizontal = Space.l),
            colors.primary,
            maxLines = 1,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/** Small files fall out of the ring while an archive is extracted, and rise into it while one is made. */
@Composable
internal fun Stream(kind: JobKind) {
    val isIn = kind == JobKind.COMPRESS || kind == JobKind.CONVERT
    if (!isIn && kind != JobKind.EXTRACT) return
    val time = rememberInfiniteTransition(label = "files")
    val turn = infiniteRepeatable<Float>(tween(Motion.STREAM_MILLIS, easing = LinearEasing))
    val now = time.animateFloat(0f, 1f, turn, label = "files")
    val files =
        listOf(
            painterResource(R.drawable.ic_image) to KindColors.picture,
            painterResource(R.drawable.ic_pdf) to KindColors.pdf,
            painterResource(R.drawable.ic_movie) to KindColors.movie,
            painterResource(R.drawable.ic_file) to KindColors.other,
        )
    val paper = MaterialTheme.colorScheme.onPrimary
    Canvas(Modifier.size(Size.ring)) {
        // With "Remove animations" the time stands at its end, and nothing is in the air
        if (now.value >= 1f) return@Canvas
        files.forEachIndexed { n, (icon, color) ->
            val way = (now.value + n / files.size.toFloat()) % 1f
            val far = if (isIn) 1f - way else way
            val side = (if (n % 2 == 0) -1 else 1) * (n + 1) * Space.m.toPx()
            val at = Offset(center.x + side * far, center.y + (size.height / 2 + Size.badge.toPx() * 2) * far * far)
            val seen = minOf((1f - far) * 4, 1f)
            card(icon, color, paper, at, seen)
        }
    }
}

private fun DrawScope.card(
    icon: Painter,
    color: Color,
    paper: Color,
    at: Offset,
    seen: Float,
) {
    val wide = Size.icon.toPx()
    translate(at.x - wide / 2, at.y - wide / 2) {
        val box =
            Area(wide, wide)
        drawRoundRect(paper, size = box, cornerRadius = CornerRadius(Corner.picture.toPx()), alpha = seen)
        val edge = Space.hair.toPx()
        translate(edge, edge) {
            val inner =
                Area(wide - edge * 2, wide - edge * 2)
            with(icon) { draw(inner, seen, ColorFilter.tint(color)) }
        }
    }
}
