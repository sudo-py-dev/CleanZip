package com.cleanzip.app.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

object Space {
    val none = 0.dp
    val hair = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
}

object Corner {
    val icon = 12.dp
    val picture = 14.dp
    val card = 20.dp

    /** Buttons and fields: half as round as they are high, so their ends are round. */
    val control = 28.dp
    val sheet = 28.dp
    val tooth = 2.dp
}

/** What can be pressed is never under [touchMin], also when it looks smaller. */
object Size {
    val choice = 40.dp
    val touchMin = 48.dp
    val mainButton = 56.dp
    val row = 58.dp
    val iconSmall = 20.dp
    val icon = 24.dp
    val badge = 40.dp
    val check = 22.dp
    val logo = 72.dp
    val picture = 72.dp

    /** One tooth of the zipper at the edge of an open archive, and the way to the next one. */
    val toothWide = 8.dp
    val toothHigh = 7.dp
    val toothStep = 14.dp
    val contentMax = 640.dp
}

object Motion {
    /** What a finger touched, and check marks. */
    fun <T> touch() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)

    /** The archive opens, and the list makes room for it. */
    fun <T> open() = spring<T>(dampingRatio = 0.78f, stiffness = 220f)

    /** After this time [open] is at rest. */
    const val OPEN_MILLIS = 1_000L

    /** Colors and whatever must not swing. */
    fun <T> calm() = spring<T>(dampingRatio = 1f, stiffness = 500f)

    /** How far the work is. It keeps its speed when the next step comes, and never goes back. */
    fun <T> glide() = spring<T>(dampingRatio = 1f, stiffness = 25f)
}
