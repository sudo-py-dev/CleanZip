package com.cleanfolder.app.hidden

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import kotlin.random.Random

/**
 * Many short visits to a screen with one list, each with other swipes, mostly back to the top.
 * One long visit is weak: a real crash came in 1 of 20 visits, at the third swipe.
 * [start] gives each visit its full list again. [change] runs after every third swipe.
 */
fun ComposeContentTestRule.swipeAtRandom(
    seeds: IntRange = 1..60,
    swipes: Int = 9,
    start: () -> Unit = {},
    change: () -> Unit = {},
    screen: @Composable () -> Unit,
) {
    var visit by mutableIntStateOf(0) // why: a new number opens the screen again
    setContent { key(visit) { screen() } }
    for (seed in seeds) {
        val moves = Random(seed)
        var at = 0 // why: the message says how far it came
        try {
            runOnUiThread {
                start()
                visit = seed
            }
            waitForIdle()
            repeat(swipes) {
                at = it + 1
                swipe(moves)
                if (at % 3 == 0) runOnUiThread(change)
                waitForIdle()
            }
        } catch (e: Throwable) {
            throw AssertionError("Random($seed), swipe $at: $e", e)
        }
    }
}

private fun ComposeContentTestRule.swipe(moves: Random) {
    val far = moves.nextFloat()
    val isOn = moves.nextInt(3) == 0
    onNode(hasScrollToIndexAction()).performTouchInput {
        if (isOn) {
            swipeUp(bottom * 0.9f, bottom * far * 0.8f, durationMillis = 200)
        } else {
            swipeDown(bottom * 0.3f, bottom * (0.35f + far * 0.6f), durationMillis = 200)
        }
    }
}
