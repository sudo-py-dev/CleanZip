package com.cleanzip.app.live

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import com.cleanzip.app.ui.theme.Space

/** The bar has a straight edge. The more it is [open], the more that edge hangs down like a filled bag. */
internal fun barPath(
    open: Float,
    size: Size,
    density: Density,
): Path {
    val hang = with(density) { Space.m.toPx() } * open.coerceAtLeast(0f)
    return Path().apply {
        lineTo(size.width, 0f)
        lineTo(size.width, size.height - hang)
        quadraticTo(size.width / 2, size.height + hang * 3, 0f, size.height - hang)
        close()
    }
}
