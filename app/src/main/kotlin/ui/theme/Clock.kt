package com.cleanzip.app.ui.theme

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

private val Activity.bars get() = WindowCompat.getInsetsController(window, window.decorView)

/** The clock and Android's signs can be read on the app's own theme, also when the phone has the other one. */
@Composable
internal fun ClockFor(dark: Boolean) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity, dark) {
        activity.bars.isAppearanceLightStatusBars = !dark
        activity.bars.isAppearanceLightNavigationBars = !dark
        onDispose {}
    }
}
