package com.cleanzip.app.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.ui.Beside
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Space

/** How much this phone makes and extracts in a second. */
@Composable
fun SpeedScreen(
    measured: Measured,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
) = Page(
    stringResource(R.string.speed_test),
    onBack = onBack,
    bottom = {
        WorkButton(
            if (measured.part != null) {
                ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, measured.part, onPress = onStop)
            } else {
                val text = if (measured.speed == null) R.string.start else R.string.measure_again
                ButtonJob(stringResource(text), R.drawable.ic_speed, onPress = onStart)
            },
        )
    },
) { modifier ->
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(vertical = Space.s),
        Arrangement.spacedBy(Space.m),
    ) {
        Beside(
            { Number(stringResource(R.string.compress), measured.speed?.compress, it) },
            { Number(stringResource(R.string.extract), measured.speed?.extract, it) },
        )
        val colors = MaterialTheme.colorScheme
        Text(
            stringResource(if (measured.hasFailed) R.string.speed_failed else R.string.speed_about),
            color = if (measured.hasFailed) colors.error else colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Number(
    name: String,
    speed: Long?,
    modifier: Modifier,
) = Surface(modifier, RoundedCornerShape(Corner.card), MaterialTheme.colorScheme.primary) {
    Column(Modifier.fillMaxWidth().padding(Space.l), Arrangement.spacedBy(Space.xs)) {
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(
            speed?.let { stringResource(R.string.in_a_second, sizeText(it)) } ?: "\u2013",
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}
