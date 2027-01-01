package com.cleanfolder.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.cleanfolder.app.Scene.actions
import com.cleanfolder.app.Scene.opened
import com.cleanfolder.app.Scene.state
import com.cleanfolder.app.Scene.way
import com.cleanfolder.app.desk.Coming
import com.cleanfolder.app.desk.canBeShown
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.inside.InsideScreen
import com.cleanfolder.app.opening.Asked
import com.cleanfolder.app.opening.Face
import com.cleanfolder.app.opening.Faces
import com.cleanfolder.app.opening.LocalFaces
import com.cleanfolder.app.opening.OpenActions
import com.cleanfolder.app.opening.OpenSheet
import com.cleanfolder.app.opening.OpenerApp
import com.cleanfolder.app.opening.OpenersScreen
import com.cleanfolder.app.opening.Remembered
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Test
import java.io.File

/** Files with the icons of their kinds, and the question which app opens them. */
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
            override fun known(
                name: String,
                file: File,
            ): Face? = Face(opened.pictures[name.length % 4].picture, true).takeIf { Kind.of(name).canBeShown }

            override suspend fun find(
                name: String,
                file: File,
                isBig: Boolean,
            ) = known(name, file)
        }

    @Composable
    private fun Folder() = CompositionLocalProvider(LocalFaces provides faces) { FoldersScreen(way, state, actions) }

    @Test fun faces() = draw("faces") { Folder() }

    @Test fun kinds() =
        draw("kinds") {
            val names =
                "Letter.docx Money.xlsx Talk.pptx" +
                    " Novel.epub Plan.pdf Notes.txt site.html Song.mp3 Game.apk x.q2"
            FoldersScreen(way, state.copy(items = names.split(' ').map { Scene.item(it, 6_000_000) }), actions)
        }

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
                InsideScreen(Scene.inside.start, state.copy(opened = opened), actions) {}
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
