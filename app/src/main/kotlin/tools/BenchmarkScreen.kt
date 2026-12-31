package com.cleanzip.app.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.rememberFeel
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/**
 * How fast this phone is. The bar opens, and the button flies up into it and becomes a dial. Each moment that is
 * measured leaves a ray around it, so every phone gets a print of its own.
 */
@Composable
fun BenchmarkScreen(
    measured: Measured,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
) {
    val isOpen = measured.isRunning || measured.speed != null
    val open = animateFloatAsState(if (isOpen) 1f else 0f, Motion.scene(), label = "open")
    var button by remember { mutableStateOf(Rect.Zero) } // why: known when it has its place
    var dial by remember { mutableStateOf(Rect.Zero) } // why: the same
    Feels(measured)
    Box {
        Page(
            stringResource(R.string.benchmark),
            onBack = onBack,
            isWide = true,
            bottom = {
                val shown = Modifier.graphicsLayer { alpha = buttonSeen(open.value) }
                Main(measured, onStart, onStop, shown.onGloballyPositioned { button = it.boundsInRoot() })
            },
        ) { modifier ->
            BoxWithConstraints(modifier) {
                val wide = maxWidth
                val high = maxHeight
                val print = @Composable { Print(measured, open) { dial = it } }
                val told = @Composable { Told(measured, open) }
                if (high < Size.roomyMiddle && wide > high) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.opensSideways(wide / 2, open)) { print() }
                        // The edge of the bar hangs a little over what is under it
                        Scrolling(Modifier.weight(1f).padding(top = Space.m), told)
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.fillMaxWidth().opens(minOf(high * PRINT_PART, wide, Size.printMax), open),
                        ) { print() }
                        // The edge of the bar hangs a little over what is under it
                        Scrolling(Modifier.weight(1f).padding(top = Space.m), told)
                    }
                }
            }
        }
        Dial(measured, open, { button }, { dial })
    }
}

@Composable
private fun Scrolling(
    modifier: Modifier,
    content: @Composable () -> Unit,
) = Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { content() }

@Composable
private fun Main(
    measured: Measured,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier,
) = WorkButton(
    if (measured.isRunning) {
        ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, measured.part, onPress = onStop)
    } else if (measured.speed == null) {
        ButtonJob(stringResource(R.string.start), R.drawable.ic_speed, onPress = onStart)
    } else {
        ButtonJob(stringResource(R.string.measure_again), R.drawable.ic_refresh, onPress = onStart)
    },
    modifier,
)

@Composable
private fun Feels(measured: Measured) {
    val feel = rememberFeel()
    val before = remember { booleanArrayOf(measured.isRunning) }
    LaunchedEffect(measured.isRunning) {
        val hasEnded = before[0] && (measured.speed != null || measured.hasFailed)
        if (hasEnded && !measured.isRunning) feel.ended(!measured.hasFailed)
        before[0] = measured.isRunning
    }
}

/** Gone while it flies as the dial, and back as Stop when that has landed. */
private fun buttonSeen(open: Float) = if (open <= LEAVES) 1f else (open * 3 - 2).coerceIn(0f, 1f)

private const val PRINT_PART = 0.61f
