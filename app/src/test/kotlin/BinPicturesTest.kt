package com.cleanfolder.app

import com.cleanfolder.app.Scene.download
import com.cleanfolder.app.bin.BinActions
import com.cleanfolder.app.bin.BinScreen
import com.cleanfolder.app.desk.InBin
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Question
import com.cleanfolder.app.desk.QuestionActions
import com.cleanfolder.app.desk.QuestionDialog
import com.cleanfolder.app.engine.Binned
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Test

/** The bin, with and without something in it. */
class BinPicturesTest(
    look: Look,
) : Pictures(look) {
    private fun item(
        name: String,
        size: Long,
        days: Int,
        isFolder: Boolean = false,
    ) = Binned(download.resolve("bin/$name"), download.resolve(name), size, isFolder, days, download)

    private val items =
        listOf(
            item("Beach.mp4", 1_200_000_000, 7),
            item("Old photos", 38_000_000, 6, isFolder = true),
            item("Plan.pdf", 2_000_000, 3),
            item("Notes for the summer holiday with the whole family.txt", 8_000, 1),
        )
    private val two = InBin(items, setOf(items[0].file, items[2].file))

    @Test fun bin() = draw("bin") { BinScreen(InBin(items), null, BinActions()) }

    @Test fun chosen() = draw("bin-chosen") { BinScreen(two, null, BinActions()) }

    @Test fun back() = draw("bin-back") { BinScreen(InBin(items), Notice.PutBack(2, 0), BinActions()) }

    @Test fun empty() = draw("bin-empty") { BinScreen(InBin(emptyList()), null, BinActions()) }

    @Test fun into() = draw("bin-into") { QuestionDialog(Question.Delete("Plan.pdf", 1, false) {}, QuestionActions()) }

    @Test fun forGood() =
        draw("bin-for-good") {
            QuestionDialog(Question.Delete("Plan.pdf", 2, false, isForGood = true) {}, QuestionActions())
        }
}
