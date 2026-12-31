package com.cleanzip.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.cleanzip.app.Scene.actions
import com.cleanzip.app.Scene.opened
import com.cleanzip.app.Scene.state
import com.cleanzip.app.Scene.way
import com.cleanzip.app.desk.Coming
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.opening.Asked
import com.cleanzip.app.opening.Face
import com.cleanzip.app.opening.Faces
import com.cleanzip.app.opening.LocalFaces
import com.cleanzip.app.opening.OpenActions
import com.cleanzip.app.opening.OpenSheet
import com.cleanzip.app.opening.OpenerApp
import com.cleanzip.app.opening.OpenersScreen
import com.cleanzip.app.opening.Remembered
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import java.io.File

/** Files with the icons of their apps, and the question which app opens them. */
class OpeningPicturesTest(
    look: Look,
) : Pictures(look) {
    private fun icon(color: Long): Bitmap =
        Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawCircle(72f, 72f, 70f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toInt() })
            Canvas(it).drawCircle(72f, 72f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = -1 })
        }

    private fun app(
        name: String,
        color: Long,
    ) = OpenerApp(name, name, icon(color))

    private val apps =
        listOf(app("Reader", 0xFFD6484F), app("Files and documents", 0xFF1D9A6C), app("Notes", 0xFFE8A317))

    private val faces =
        object : Faces {
            override val version = MutableStateFlow(0)

            override fun known(
                name: String,
                file: File?,
            ): Face? =
                when (Kind.of(name)) {
                    Kind.PICTURE, Kind.MOVIE ->
                        if (file ==
                            null
                        ) {
                            Face(apps[1].icon, false)
                        } else {
                            Face(opened.pictures[name.length % 4].picture, true)
                        }
                    Kind.PDF -> Face(apps[0].icon, false)
                    Kind.OTHER -> Face(apps[2].icon, false).takeIf { name.endsWith("txt") }
                    else -> null
                }

            override suspend fun find(
                name: String,
                file: File?,
            ) = known(name, file)
        }

    @Composable
    private fun Folder() = CompositionLocalProvider(LocalFaces provides faces) { FoldersScreen(way, state, actions) }

    @Test fun faces() = draw("faces") { Folder() }

    @Test fun facesChosen() =
        draw("faces-chosen") {
            val picked =
                state.items
                    .orEmpty()
                    .filter { it.kind != Kind.FOLDER }
                    .map { it.file }
                    .take(4)
                    .toSet()
            CompositionLocalProvider(LocalFaces provides faces) {
                FoldersScreen(way, state.copy(picked = picked), actions)
            }
        }

    @Test fun facesInside() =
        draw("faces-inside") {
            CompositionLocalProvider(LocalFaces provides faces) {
                InsideScreen(Scene.inside.start, state.copy(opened = opened), way, actions) {}
            }
        }

    @Test fun openWith() =
        draw("open-with") {
            Folder()
            OpenSheet(Asked("Plan.pdf", File("Plan.pdf"), "application/pdf", apps, chosen = "Reader"), OpenActions())
        }

    @Test fun whatIsIt() =
        draw("what-is-it") {
            Folder()
            OpenSheet(Asked("data.bin", File("data.bin")), OpenActions())
        }

    @Test fun openers() =
        draw("openers") {
            OpenersScreen(listOf(Remembered("pdf", apps[0]), Remembered("txt", null)), {}, {}) {}
        }

    @Test fun noOpeners() = draw("openers-none") { OpenersScreen(emptyList(), {}, {}) {} }

    @Test fun taking() =
        draw("taking") {
            Folder()
            Taking(Coming("Notes for the summer holiday with the whole family.txt", 0.4f)) {}
        }
}
