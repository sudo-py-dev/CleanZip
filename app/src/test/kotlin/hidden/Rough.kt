package com.cleanfolder.app.hidden

import android.os.Bundle
import android.os.Parcel
import kotlin.random.Random

/** What a person can do on one screen, and what must be true after every step. */
class Use(
    val actions: Map<String, () -> Unit>,
    val check: () -> Unit,
)

/** Presses everything in a random order. A failure says the number and the last steps, so it can be repeated. */
fun useAtRandom(
    seeds: IntRange = 1..80,
    steps: Int = 40,
    open: () -> Use,
) {
    for (seed in seeds) {
        val use = open()
        val random = Random(seed)
        val done = ArrayList<String>()
        try {
            repeat(steps) {
                val (name, action) = use.actions.entries.random(random)
                done += name
                action()
                use.check()
            }
        } catch (e: Throwable) {
            throw AssertionError("Random($seed), the last steps: ${done.takeLast(8)}", e)
        }
    }
}

/** How much Android has to keep for this screen. Over about 1 MB the app ends when it goes away. */
fun Bundle.bytes(): Int {
    val parcel = Parcel.obtain()
    return try {
        parcel.writeBundle(this)
        parcel.dataSize()
    } finally {
        parcel.recycle()
    }
}
