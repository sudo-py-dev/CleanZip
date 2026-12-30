package com.cleanzip.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.crash.CrashScreen
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Fresh
import com.cleanzip.app.desk.Inside
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.desk.Question
import com.cleanzip.app.desk.QuestionActions
import com.cleanzip.app.desk.QuestionDialog
import com.cleanzip.app.desk.Shot
import com.cleanzip.app.desk.Work
import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Entry
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.Way
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Tree
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test
import java.io.File

/** Every screen with made-up files. */
class PicturesTest(
    look: Look,
) : Pictures(look) {
    private val download = File("/phone/Download")
    private val trip = download.resolve("Trip.rar")
    private val way = Way("Download", "Phone \u203A Download")
    private val actions = FoldersActions(onUp = {})

    private fun item(
        name: String,
        amount: Long,
        kind: Kind = Kind.of(name),
    ) = Item(download.resolve(name), kind, amount)

    private val items =
        listOf(
            item("Music", 38, Kind.FOLDER),
            item("Work", 12, Kind.FOLDER),
            item("Beach.mp4", 1_200_000_000),
            item("Invoices.zip", 4_000_000),
            item("Notes for the summer holiday with the whole family.txt", 8_000),
            item("Plan.pdf", 2_000_000),
            item("Sunset.jpg", 6_000_000),
            item("Trip.rar", 310_000_000),
        )

    private fun entry(
        index: Int,
        path: String,
        size: Long,
    ) = Entry(index, path, false, size, null, false)

    private val contents =
        Contents(
            trip,
            List(8) { entry(it, "Trip/IMG_10$it.jpg", 22_500_000) } +
                entry(8, "Trip/Dive.mp4", 110_000_000) + entry(9, "Trip/Day 2/Route.gpx", 40_000) +
                entry(10, "Trip/Day 2/Boat.jpg", 111_000_000) + entry(11, "Trip/Tickets.pdf", 1_000_000),
            310_000_000,
            null,
        )
    private val inside = Tree.of(contents).let { Inside(contents, it, Tree.startOf(it)) }
    private val shots = List(4) { Shot(it, sky(it)) }
    private val opened = Opened(trip, inside, shots)
    private val state = DeskState(download, items)
    private val fresh = Fresh(download.resolve("Trip"), trip, 12)
    private val after = state.copy(items = items + item("Trip", 5, Kind.FOLDER), fresh = fresh)

    /** Something that looks like a photo. */
    private fun sky(number: Int): Bitmap {
        val (top, low) =
            listOf(
                0x3A7BD5 to 0xF9D29D,
                0x0F2027 to 0x2C9C8F,
                0xEB5E55 to 0xFDE8C9,
                0x5B86E5 to 0xA8E6CF,
            )[number]
        val solid = 0xFF000000.toInt()
        return Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888).also {
            val paint = Paint()
            paint.shader = LinearGradient(0f, 0f, 0f, 160f, solid or top, solid or low, Shader.TileMode.CLAMP)
            Canvas(it).drawPaint(paint)
            Canvas(it).drawCircle(45f + number * 20, 60f, 16f, Paint().apply { color = 0xFFFFF4D6.toInt() })
        }
    }

    @Test fun access() = draw("access") { AccessScreen(hasNoPage = false) {} }

    @Test fun folders() = draw("folders") { FoldersScreen(way, state, actions) }

    @Test fun empty() = draw("empty") { FoldersScreen(way, state.copy(items = emptyList()), actions) }

    @Test fun opened() = draw("opened") { FoldersScreen(way, state.copy(opened = opened), actions) }

    @Test fun chosen() =
        draw("chosen") { FoldersScreen(way, state.copy(opened = opened.copy(chosen = setOf(8, 9))), actions) }

    @Test fun working() =
        draw("working") {
            FoldersScreen(way, state.copy(opened = opened.copy(work = Work(402_000_000, 0.55f, 9, 14))), actions)
        }

    @Test fun fresh() = draw("fresh") { FoldersScreen(way, after, actions) }

    @Test fun partly() =
        draw("partly") { FoldersScreen(way, after.copy(notice = Notice.Partly(broken = 2, refused = 1)), actions) }

    @Test fun failed() =
        draw("failed") {
            val problem = Problem.MissingPart("Trip.part3.rar")
            FoldersScreen(way, state.copy(notice = Notice.Failed(problem)), actions)
        }

    @Test fun inside() = draw("inside") { InsideScreen(inside.start, opened.copy(chosen = setOf(1, 9)), actions) {} }

    private fun ask(
        name: String,
        question: Question,
    ) = draw(name) { QuestionDialog(question, QuestionActions()) }

    @Test fun password() = ask("password", Question.Password(wasWrong = false))

    @Test fun wrongPassword() = ask("password-wrong", Question.Password(wasWrong = true))

    @Test fun sameName() = ask("same-name", Question.SameName("IMG_101.jpg") {})

    @Test fun huge() = ask("huge", Question.Huge(4_800_000_000_000))

    @Test fun crash() = draw("crash") { CrashScreen("App: 0.0.1 (1)\nAndroid: 15 (API 35)", {}, {}) { true } }

    /** The archive opens, works, and closes again with its new folder above it. */
    @Test
    fun motion() {
        var now by mutableStateOf(state) // why: the test goes on to the next moment
        draw("motion-0") { FoldersScreen(way, now, actions) }

        fun next(
            name: String,
            state: DeskState,
        ) {
            compose.runOnUiThread {
                now = state
                Snapshot.sendApplyNotifications()
            }
            moments("motion-$name")
        }
        next("1-open", state.copy(opened = opened))
        next("2-work", state.copy(opened = opened.copy(work = Work(402_000_000, 0.6f, 9, 3))))
        next("3-done", after)
    }
}
