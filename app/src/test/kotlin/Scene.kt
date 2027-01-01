package com.cleanfolder.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Fresh
import com.cleanfolder.app.desk.Inside
import com.cleanfolder.app.desk.Opened
import com.cleanfolder.app.desk.Shot
import com.cleanfolder.app.engine.Contents
import com.cleanfolder.app.engine.Entry
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Space
import com.cleanfolder.app.folders.FoldersActions
import com.cleanfolder.app.folders.Way
import com.cleanfolder.app.inside.Tree
import com.cleanfolder.app.ui.wayText
import java.io.File

/** A folder with made-up files, and an archive in it, for all pictures. */
internal object Scene {
    val download = File("/phone/Download")
    val trip = download.resolve("Trip.rar")
    val way = Way("Download", wayText(listOf("Phone", "Download")), wayText(listOf("Phone")))
    val actions = FoldersActions()

    fun item(
        name: String,
        amount: Long,
        kind: Kind = Kind.of(name),
    ) = Item(download.resolve(name), kind, amount, 1_798_000_000_000 + name.length * 3_700_000L)

    val items =
        listOf(
            item("Beach.mp4", 1_200_000_000),
            item("Invoices.zip", 4_000_000),
            item("Notes for the summer holiday with the whole family.txt", 8_000),
            item("Plan.pdf", 2_000_000),
            item("Sunset.jpg", 6_000_000),
            item("Trip.rar", 310_000_000),
            item("Music", 38, Kind.FOLDER),
            item("Work", 12, Kind.FOLDER),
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
    val inside = Tree.of(contents).let { Inside(contents, it, Tree.startOf(it)) }
    private val shots = List(4) { Shot(it, sky(it)) }
    val opened = Opened(trip, inside, shots)
    val state = DeskState(download, items, space = Space(422_000_000_000, 478_000_000_000))
    private val fresh = Fresh(listOf(download.resolve("Trip")), trip)
    val after = state.copy(items = items + item("Trip", 5, Kind.FOLDER), fresh = fresh)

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
}
