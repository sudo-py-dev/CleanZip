package com.cleanfolder.app

import androidx.compose.runtime.Composable
import com.cleanfolder.app.desk.Doubt
import com.cleanfolder.app.desk.Goal
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Written
import com.cleanfolder.app.engine.Origin
import com.cleanfolder.app.engine.Paper
import com.cleanfolder.app.engine.Stamp
import com.cleanfolder.app.files.TextKind
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import com.cleanfolder.app.write.DoubtActions
import com.cleanfolder.app.write.DoubtDialog
import com.cleanfolder.app.write.FindBar
import com.cleanfolder.app.write.LinkDialog
import com.cleanfolder.app.write.Script
import com.cleanfolder.app.write.Sign
import com.cleanfolder.app.write.Span
import com.cleanfolder.app.write.WriteActions
import com.cleanfolder.app.write.WriteScreen
import com.cleanfolder.app.write.press
import org.junit.Test
import java.io.File

/** Texts, to write and to read. */
class WritePicturesTest(
    look: Look,
) : Pictures(look) {
    private val trip =
        """
        # Trip to the sea

        We leave on **Friday** at 8. All about it is [here](https://example.org).

        ## To pack
        - [x] Tickets
        - [ ] Sun cream
        - [ ] Towels for all of us, and one more for the dog

        > Bring the *blue* bag.

        | Day | Where |
        |-----|-------|
        | Fri | Haifa |
        | Sat | Acre  |

        1. First `cd trip`
        2. Then the rest
           - with a dot

        ```
        ./gradlew assemble --a-long-word-that-goes-on-and-on
        ```
        """.trimIndent()

    private val hebrew = "# טיול לים\n\nיוצאים ביום **שישי** בשעה 8, עם Trip.md ביד.\n\n- [ ] כרטיסים\n- [x] מגבות\n"

    private val code =
        """
        /** Says hello. */
        fun hello(name: String): String {
            val times = 3 // enough
            return "Hello ${'$'}name ".repeat(times)
        }
        """.trimIndent()

    private fun written(
        text: String,
        name: String,
        isReading: Boolean = false,
        isChanged: Boolean = false,
        doubt: Doubt? = null,
        archive: String? = null,
    ): Written {
        val file = Scene.download.resolve(name)
        val origin = Origin(file.path, Stamp(1, 1))
        val goal =
            if (archive == null) {
                Goal.OnPhone(file, origin)
            } else {
                Goal.InArchive(File("/phone/$archive"), "Trip/$name", true, origin)
            }
        val script = Script(text, if (isChanged) "" else text)
        val kind = TextKind.of(name) ?: TextKind.PLAIN
        return Written(file, goal, kind, Paper(text), script, isReading, doubt = doubt)
    }

    /** The text is read away from the screen, so the picture has to wait for it. */
    private fun page(
        name: String,
        screen: @Composable () -> Unit,
    ) = draw(name, { compose ->
        repeat(10) {
            Thread.sleep(40)
            compose.mainClock.advanceTimeBy(40)
        }
    }, screen)

    @Composable
    private fun Show(
        written: Written,
        notice: Notice? = null,
    ) = WriteScreen(
        written,
        TextLook(),
        notice,
        WriteActions(),
    )

    @Test fun write() = page("write") { Show(written(trip, "Trip.md", isChanged = true)) }

    @Test fun read() = page("write-read") { Show(written(trip, "Trip.md", isReading = true)) }

    @Test fun code() = page("write-code") { Show(written(code, "Hello.kt")) }

    @Test fun hebrew() = page("write-hebrew") { Show(written(hebrew, "טיול.md", isChanged = true)) }

    @Test fun hebrewRead() = page("write-hebrew-read") { Show(written(hebrew, "טיול.md", isReading = true)) }

    @Test fun signs() =
        page("write-signs") {
            val script = written("one\ntwo", "a.md")
            script.script.selection = Span(0, 7)
            script.script.press(Sign.BOX)
            Show(script, Notice.Restored)
        }

    @Test fun empty() = page("write-empty") { Show(written("", "New.txt")) }

    @Test fun long() =
        page("write-long") {
            val text = (1..30_000).joinToString("\n") { "08:00:$it the server says that all is well" }
            Show(written(text, "server.log", isReading = true))
        }

    @Test fun find() = draw("write-find") { FindBar("trip", 3, 1, {}, {}, {}) }

    private fun ask(doubt: Doubt) =
        draw("write-ask-${doubt.name.lowercase()}") {
            val written = written(trip, "Trip.md", isChanged = true, doubt = doubt, archive = "Summer.zip")
            DoubtDialog(written, doubt, DoubtActions())
        }

    @Test fun leaving() = ask(Doubt.LEAVING)

    @Test fun changed() = ask(Doubt.CHANGED)

    @Test fun letters() = ask(Doubt.LETTERS)

    @Test fun inside() = ask(Doubt.ARCHIVE)

    @Test fun copy() = ask(Doubt.COPY)

    @Test fun link() = draw("write-link") { LinkDialog("https://example.org/a/long/way?with=words", {}, {}) }
}
