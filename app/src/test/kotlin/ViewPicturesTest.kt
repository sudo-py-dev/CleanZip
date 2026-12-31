package com.cleanzip.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Shown
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.opening.Face
import com.cleanzip.app.opening.Faces
import com.cleanzip.app.opening.LocalFaces
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import com.cleanzip.app.view.FilmTime
import com.cleanzip.app.view.ViewActions
import com.cleanzip.app.view.ViewFoot
import com.cleanzip.app.view.ViewScreen
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import java.io.File

/** Photos and videos on the whole screen. */
class ViewPicturesTest(
    look: Look,
) : Pictures(look) {
    private val items = List(9) { Scene.item(if (it == 5) "VID_9.mp4" else "IMG_10$it.jpg", 6_000_000) }

    private val faces =
        object : Faces {
            override val version = MutableStateFlow(0)

            override fun known(
                name: String,
                file: File?,
            ) = Face(Scene.opened.pictures[items.indexOfFirst { it.file == file } % 4].picture, true)

            override suspend fun find(
                name: String,
                file: File?,
            ) = known(name, file)
        }

    @Composable
    private fun View(
        shown: Shown,
        notice: Notice? = null,
        found: Faces? = faces,
    ) = CompositionLocalProvider(LocalFaces provides found) { ViewScreen(shown, notice, ViewActions()) }

    @Test fun view() = draw("view") { View(Shown(items, 3, true)) }

    @Test fun film() = draw("view-film") { View(Shown(items, 5, true)) }

    @Test fun alone() = draw("view-alone") { View(Shown(items.take(1), 0, false)) }

    @Test fun taken() = draw("view-taken") { View(Shown(items, 0, true), Notice.Failed(Problem.NameTaken())) }

    @Test fun strange() = draw("view-strange") { View(Shown(items, 0, true), found = null) }

    @Test fun time() =
        draw("view-time") {
            Box(Modifier.fillMaxSize().background(Color.Black), Alignment.BottomCenter) {
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    ViewFoot(true, null, ViewActions()) { FilmTime(75_000, 214_000) {} }
                }
            }
        }
}
