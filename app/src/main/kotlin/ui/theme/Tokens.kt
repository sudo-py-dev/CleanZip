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

    /** So far a new page comes from the side. */
    val way = 20.dp
}

object Corner {
    val picture = 4.dp
    val preview = 6.dp
    val card = 8.dp

    /** Buttons and fields. */
    val control = 10.dp
    val sheet = 16.dp
}

/** What can be pressed is never under [touchMin], also when it looks smaller. */
object Size {
    val choice = 40.dp
    val touchMin = 48.dp
    val mainButton = 56.dp
    val bar = 56.dp

    /** A round tool in the open bar, and the ring that it becomes. */
    val tool = 56.dp
    val ring = 112.dp

    /** From this height on there is room for the open bar. */
    val roomy = 520.dp

    /** Below this width the title does not fit beside the tools. */
    val narrow = 360.dp

    /** A page between its bar and its button that is lower has no room for a picture above its text. */
    val roomyMiddle = 320.dp
    val printMax = 480.dp
    val row = 64.dp
    val rowSmall = 56.dp
    val line = 1.dp

    /** The bars with what fills the phone, and with the sizes of an archive. */
    val fillBar = 12.dp
    val iconSmall = 20.dp
    val icon = 24.dp
    val badge = 40.dp
    val file = 32.dp

    /** The icon of another app, and the mark on a film. */
    val app = 36.dp
    val play = 20.dp
    val mark = 18.dp
    val check = 22.dp
    val logo = 72.dp

    /** A small picture below the big one, and the one that is shown. */
    val shot = 40.dp
    val shotNow = 56.dp

    /** The small pictures and the tools together. */
    val viewFoot = 136.dp

    /** The circle around the picture of an empty page. */
    val medal = 88.dp
    val picture = 72.dp

    /** What is in the chosen cell of a table. More than this moves. */
    val cellLine = 112.dp

    /** A new file on the main screen, and a picture in the wall of them. */
    val recentWide = 136.dp
    val recentHigh = 104.dp
    val wallMin = 104.dp

    /** On a card of Clean phone. */
    val face = 56.dp

    val contentMax = 640.dp
    val side = 312.dp
    val menu = 232.dp
}

object Motion {
    /** What a finger touched, and check marks. */
    fun <T> touch() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)

    /** A line goes to its new place in the list. */
    fun <T> open() = spring<T>(dampingRatio = 0.78f, stiffness = 220f)

    /** The bar opens, and all that is in it goes to its place. */
    fun <T> scene() = spring<T>(dampingRatio = 0.72f, stiffness = 130f)

    /** A file on its way out of the ring, and how long the check mark stays. */
    const val STREAM_MILLIS = 2_600
    const val DONE_MILLIS = 1_600L

    /** What is done sooner needs no window. */
    const val PATIENCE_MILLIS = 400L

    /** A page or an icon that comes in: light, short, and without a swing. */
    fun <T> soft() = spring<T>(dampingRatio = 1f, stiffness = 260f)

    /** Half a wave of what floats while something is at work. */
    const val FLOAT_MILLIS = 1_600

    /** Colors and whatever must not swing. */
    fun <T> calm() = spring<T>(dampingRatio = 1f, stiffness = 500f)

    /** How far the work is. It keeps its speed when the next step comes, and never goes back. */
    fun <T> glide() = spring<T>(dampingRatio = 1f, stiffness = 25f)
}
