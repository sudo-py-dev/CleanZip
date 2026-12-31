package com.cleanzip.app

import com.cleanzip.app.Scene.download
import com.cleanzip.app.engine.NewName
import com.cleanzip.app.engine.Numbering
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.names.NamesScreen
import com.cleanzip.app.names.Naming
import com.cleanzip.app.names.NamingActions
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** One name for many files. */
class NamesPicturesTest(
    look: Look,
) : Pictures(look) {
    private val old = listOf("IMG_100.jpg", "IMG_101.jpg", "IMG_102.jpg", "VID_9.mp4").map(download::resolve)

    private fun naming(
        bare: String,
        name: (Int) -> String,
        problemAt: Int = -1,
    ) = Naming(
        bare,
        Numbering.PLAIN,
        old.mapIndexed { at, file ->
            val problem = if (at == problemAt) Problem.NameTaken() else null
            NewName(file, download.resolve(name(at + 1) + "." + file.extension), problem)
        },
    )

    @Test fun names() = draw("names") { NamesScreen(naming("Trip", { "Trip $it" }), NamingActions()) }

    @Test fun taken() = draw("names-taken") { NamesScreen(naming("Trip", { "Trip $it" }, 1), NamingActions()) }

    @Test fun empty() =
        draw("names-empty") {
            NamesScreen(Naming("", Numbering.PLAIN, old.map { NewName(it, it) }), NamingActions())
        }
}
