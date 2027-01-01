package com.cleanzip.app

import com.cleanzip.app.Scene.download
import com.cleanzip.app.desk.FillLine
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Question
import com.cleanzip.app.desk.QuestionActions
import com.cleanzip.app.desk.QuestionDialog
import com.cleanzip.app.files.AppUse
import com.cleanzip.app.files.Fill
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.Space
import com.cleanzip.app.files.Spare
import com.cleanzip.app.files.Stuffing
import com.cleanzip.app.files.Twins
import com.cleanzip.app.fill.AppActions
import com.cleanzip.app.fill.AppsScreen
import com.cleanzip.app.fill.CleanScreen
import com.cleanzip.app.fill.FillActions
import com.cleanzip.app.fill.FillScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** What fills the phone, closed, open, and while it is counted. */
class FillPicturesTest(
    look: Look,
) : Pictures(look) {
    private val phone = checkNotNull(download.parentFile)

    private fun item(
        name: String,
        size: Long,
    ) = Item(phone.resolve(name), Kind.of(name), size, 1_796_000_000_000)

    private val movies =
        listOf(
            item("DCIM/Camera/Wedding of Noa and Daniel, the whole evening.mp4", 4_800_000_000),
            item("Movies/Trip to the sea.mp4", 2_100_000_000),
            item("Download/Lecture 7.mkv", 900_000_000),
        )
    private val fill =
        Fill(
            phone,
            Space(422_000_000_000, 478_000_000_000),
            48_210,
            mapOf(
                Stuffing.MOVIES to 168_000_000_000,
                Stuffing.PICTURES to 96_000_000_000,
                Stuffing.MUSIC to 21_000_000_000,
                Stuffing.ARCHIVES to 14_600_000_000,
                Stuffing.DOCUMENTS to 3_200_000_000,
                Stuffing.OTHERS to 5_400_000_000,
            ),
            mapOf(Stuffing.MOVIES to movies),
            movies,
            bin = 3_800_000_000,
            spare =
                mapOf(
                    Spare.INSTALLERS to listOf(item("Download/Maps 11.apk", 640_000_000)),
                    Spare.LEFTOVERS to
                        listOf(
                            item("Download/Lecture 9.mkv.crdownload", 85_000_000),
                            Item(phone.resolve("Old game"), Kind.FOLDER, 0, 1_796_000_000_000),
                        ),
                    Spare.DOWNLOADS to listOf(item("Download/Manual of the car.pdf", 410_000_000)),
                    Spare.OLD to movies,
                ),
            isDone = true,
        )
    private val apps =
        listOf(
            AppUse("a", "Messages and photos of the family", 6_200_000_000, 2_100_000_000, canGo = true),
            AppUse("b", "Music", 3_900_000_000, 1_200_000_000, canGo = true),
            AppUse("c", "Maps", 1_100_000_000, 90_000_000),
        )
    private val twins =
        listOf(
            Twins(listOf(item("DCIM/Camera/Beach.mp4", 1_200_000_000), item("Download/Beach (1).mp4", 1_200_000_000))),
            Twins(listOf("Work", "Download", "Documents").map { item("$it/Plan.pdf", 4_000_000) }),
        )
    private val closed = Filled(fill, listOf(phone))
    private val doubles = closed.copy(open = FillLine.Doubles)

    private fun draw(
        name: String,
        filled: Filled,
    ) = draw(name) { FillScreen(filled, null, FillActions(onCache = {})) }

    @Test fun closed() = draw("fill", closed)

    private fun clean(
        name: String,
        filled: Filled,
        notice: Notice? = null,
    ) = draw(name) { CleanScreen(filled, notice, FillActions(onCache = {})) }

    @Test fun clean() = clean("clean", closed.copy(twins = twins, apps = apps))

    @Test fun cleanCounting() = clean("clean-counting", Filled(Fill(phone, Space(1, 2), 12_500), listOf(phone)))

    @Test fun leftovers() = clean("clean-leftovers", closed.copy(open = FillLine.Can(Spare.LEFTOVERS), twins = twins))

    @Test fun allApps() = draw("apps") { AppsScreen(apps, AppActions()) {} }

    @Test fun hiddenApps() = draw("apps-allow") { AppsScreen(apps.map { it.copy(size = null) }, AppActions()) {} }

    @Test fun apps() = draw("fill-apps", closed.copy(open = FillLine.Apps, apps = apps))

    @Test fun allow() = draw("fill-allow", closed.copy(open = FillLine.Apps))

    @Test fun freed() = clean("clean-freed", closed.copy(twins = twins), Notice.Freed(3_390_000_000))

    @Test fun open() =
        draw(
            "fill-open",
            closed.copy(open = FillLine.Of(Stuffing.MOVIES), chosen = setOf(movies[0].file)),
        )

    @Test fun counting() =
        draw(
            "fill-counting",
            closed.copy(
                fill = fill.copy(files = 12_500, isDone = false, huge = emptyList()),
                storages = listOf(phone, download),
            ),
        )

    @Test fun comparing() = clean("clean-comparing", doubles.copy(part = 0.4f))

    @Test fun doubles() = clean("clean-doubles", doubles.copy(twins = twins, chosen = setOf(twins[0].items[1].file)))

    @Test fun question() =
        draw("fill-question") {
            QuestionDialog(Question.Delete("Trip to the sea.mp4", 1, false, goForGood = {}) {}, QuestionActions())
        }
}
