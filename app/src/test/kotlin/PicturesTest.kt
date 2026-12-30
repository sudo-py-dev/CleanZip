package com.cleanzip.app

import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.after
import com.cleanzip.app.Scene.items
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.way
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** Every screen with made-up files. */
class PicturesTest(
    look: Look,
) : Pictures(look) {
    @Test fun access() = draw("access") { AccessScreen(hasNoPage = false) {} }

    @Test fun folders() = draw("folders") { FoldersScreen(way, state, actions) }

    @Test fun empty() = draw("empty") { FoldersScreen(way, state.copy(items = emptyList()), actions) }

    @Test fun fresh() = draw("fresh") { FoldersScreen(way, after, actions) }

    @Test fun failed() =
        draw("failed") {
            val problem = Problem.MissingPart("Trip.part3.rar")
            FoldersScreen(way, state.copy(notice = Notice.Failed(problem)), actions)
        }
}
