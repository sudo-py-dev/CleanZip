package com.cleanfolder.app

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.app.Application
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import android.widget.EditText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.net.toUri
import androidx.core.view.children
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry.getInstrumentation
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Manner
import com.cleanfolder.app.engine.sample
import com.cleanfolder.app.engine.zip
import com.cleanfolder.app.files.linkIn
import com.cleanfolder.app.hidden.readOnePhotoFirst
import com.cleanfolder.app.inside.Tree
import com.cleanfolder.app.inside.contents
import com.cleanfolder.app.pdf.FakePdf
import com.cleanfolder.app.pdf.Pdf
import com.cleanfolder.app.pdf.PhonePdf
import com.cleanfolder.app.settings.ExtractTo
import com.cleanfolder.app.settings.SettingsStore
import com.cleanfolder.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

/** The whole app on an older Android, where the access can be given to a test. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val app: Application = RuntimeEnvironment.getApplication()
    private val download by lazy { Environment.getExternalStorageDirectory().resolve("Download").apply { mkdirs() } }

    /** It remembers the storage of the first test, but each test has another one. */
    @Before
    fun forgetStorage() {
        val known =
            FileProvider::class.java
                .getDeclaredField("sCache")
                .apply { isAccessible = true }
                .get(null)
        (known as MutableMap<*, *>).clear()
    }

    @Before fun warmUp() = readOnePhotoFirst()

    private fun begin(
        isHome: Boolean = false,
        fill: (File) -> Unit,
    ) {
        fill(download)
        shadowOf(app).grantPermissions(READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE)
        compose.activityRule.scenario.recreate()
        if (!isHome) press("Downloads")
    }

    /** The texts have signs that nobody sees, which hold a name together. */
    private fun has(text: String) =
        SemanticsMatcher("has $text") { node ->
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .any { it.text.filterNot(::isUnseen) == text }
        }

    private fun isUnseen(char: Char) = char.category == CharCategory.FORMAT

    private fun shows(text: String) =
        compose.waitUntil("$text is shown", 10_000) { compose.onAllNodes(has(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun press(text: String) {
        shows(text)
        compose.onAllNodes(has(text)).onLast().performClick() // the button is under a title with the same word
    }

    private fun here() = (app as CleanFolderApp).desk.state.value

    @Test
    fun `the main screen leads to every photo, and Back leads to it again`() {
        begin(isHome = true) {
            it
                .resolve("Deep")
                .apply { mkdirs() }
                .resolve("sea.jpg")
                .writeBytes(ByteArray(9))
        }
        find("Photos")
        shows("1 file \u00B7 9\u00A0bytes")
        assertEquals(
            "sea.jpg",
            here()
                .items
                ?.single()
                ?.file
                ?.name,
        )
        back()
        shows("Clean phone")
    }

    @Test
    fun `Back from a folder leads up only to where the main screen led, and then to it`() {
        begin {
            it
                .resolve("Work")
                .apply { mkdirs() }
                .resolve("a.txt")
                .writeText("x")
        }
        press("Work")
        shows("a.txt")
        back()
        compose.waitUntil(10_000) { here().folder?.name == "Download" }
        back()
        shows("Clean phone")
    }

    @Test
    fun `what was searched from the main screen is shown in its folder`() {
        begin(isHome = true) {
            it
                .resolve("Work")
                .apply { mkdirs() }
                .resolve("Deep")
                .mkdirs()
        }
        press("Search all files")
        compose.onNode(hasSetTextAction()).performTextInput("Deep")
        press("Deep")
        shows("This folder is empty")
        assertEquals("Deep", here().folder?.name)
        back()
        shows("Clean phone")
    }

    @Test
    fun `the main screen leads to Clean phone, the apps and the bin, and Back from each of them`() {
        begin(isHome = true) { it.resolve("a.txt").writeText("x") }
        listOf("Clean phone" to "can be free again", "Apps" to "Apps", "Bin" to "Bin").forEach { (name, sign) ->
            shows("Recent")
            find(name)
            shows(sign)
            compose.waitUntil(10_000) { compose.onAllNodes(has("Recent")).fetchSemanticsNodes().isEmpty() }
            back()
        }
        shows("Recent")
    }

    private fun write(
        label: String,
        text: String,
    ) = compose
        .onNode(hasSetTextAction() and hasText(label))
        .performScrollTo()
        .performTextInput(text)

    @Test
    fun `a file goes from a folder into the safe folder, is read there, and is locked behind the person`() {
        begin { it.resolve("codes.txt").writeText("the secret") }
        hold("codes.txt")
        compose.onNodeWithContentDescription("More").performClick()
        press("Into the safe folder")
        shows("New password")
        write("New password", "summer day")
        write("The same again", "summer day")
        press("Go on")
        shows("Write this on paper")
        press("I wrote it down")
        press("Done")
        press("codes.txt")
        shows("In the safe folder you can only read it. Take it out to change it.")
        assertFalse(download.resolve("codes.txt").exists())
        compose.activityRule.scenario.onActivity {
            assertTrue(it.window.attributes.flags and FLAG_SECURE != 0)
        }
        compose.onNodeWithContentDescription("More").performClick()
        shows("Search")
        listOf("Send", "Open with", "Save a copy").forEach { assertEquals(it, 0, count(it)) }
        // Another app is in front now
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        shows("It is locked")
        assertEquals(0, count("codes.txt"))
        compose.onNode(hasSetTextAction()).performTextInput("summer day")
        press("Open")
        hold("codes.txt")
        press("Take out")
        shows("1 item is back in its place.")
        assertEquals("the secret", download.resolve("codes.txt").readText())
    }

    @Test
    fun `the plus of the safe folder leads to the files, and Back to it again`() {
        begin(isHome = true) { it.resolve("a.txt").writeText("x") }
        find("Safe folder")
        shows("New password")
        write("New password", "summer day")
        write("The same again", "summer day")
        press("Go on")
        press("I wrote it down")
        press("Done")
        shows("Nothing is here yet. Touch + to put files in.")
        compose.onNodeWithContentDescription("Put files in").performClick()
        press("a.txt")
        press("Put 1 into the safe folder")
        shows("1 file is in the safe folder now.")
        shows("a.txt")
        back()
        shows("Clean phone")
        find("Safe folder")
        shows("It is locked")
    }

    private fun count(text: String) = compose.onAllNodes(has(text)).fetchSemanticsNodes().size

    /** For what can be below the edge of the screen. */
    private fun find(text: String) {
        shows(text)
        compose
            .onAllNodes(has(text))
            .onFirst()
            .performScrollTo()
            .performClick()
    }

    @Test
    fun `without the access it asks for it`() {
        shows("Allow access to files")
        compose.onNodeWithText("Allow access to files").assertIsDisplayed()
    }

    @Test
    fun `open, extract, and look into the new folder`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9), "b/c.txt" to ByteArray(7)) }
        press("Trip.zip")
        extract()
        shows("Trip")
        shows("b")
        assertEquals(9L, download.resolve("Trip/a.txt").length())
    }

    @Test
    fun `a skill opens like a folder and can be extracted`() {
        begin { it.zip("a.zip", "a.txt" to ByteArray(9)).renameTo(it.resolve("Notes.skill")) }
        press("Notes.skill")
        extract()
        shows("Notes")
        assertEquals(9L, download.resolve("Notes/a.txt").length())
    }

    @Test
    fun `an open archive and a choice in it outlive a turn of the phone`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9), "b/c.txt" to ByteArray(7)) }
        press("Trip.zip")
        shows("a.txt")
        hold("a.txt")
        shows("1 chosen")
        compose.activityRule.scenario.recreate()
        shows("1 chosen")
    }

    @Test
    fun `a phone without a lock of its own does not offer to remember a password`() {
        begin { it.sample("rar5-hidden.rar") }
        val lock = shadowOf(app.getSystemService(KeyguardManager::class.java))
        listOf(false, true).forEach { isSecure ->
            lock.setIsDeviceSecure(isSecure)
            shows("rar5-hidden.rar")
            compose.onAllNodes(has("rar5-hidden.rar")).onFirst().performClick() // the last one is in the history
            shows("This archive is locked")
            assertEquals(if (isSecure) 1 else 0, compose.onAllNodes(has("Remember it")).fetchSemanticsNodes().size)
            press("Cancel")
            compose.waitForIdle()
        }
    }

    @Test
    fun `back goes out of the folder in the archive, then closes it`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9), "b/c.txt" to ByteArray(7)) }
        press("Trip.zip")
        press("b")
        shows("c.txt")
        back()
        shows("a.txt")
        back()
        compose.waitUntil(10_000) {
            (app as CleanFolderApp)
                .desk.state.value.opened == null
        }
        shows("Trip.zip")
    }

    @Test
    fun `choose a file, compress it, and share the archive`() {
        begin { it.resolve("a.txt").writeText("some text") }
        hold("a.txt")
        touch("Compress")
        shows("7z")
        press("Compress")
        press("Share the archive")
        assertTrue(download.resolve("a.zip").length() > 0)
        val sent = compose.runOnIdle { shadowOf(app).nextStartedActivity }
        assertEquals(Intent.ACTION_CHOOSER, sent.action)
    }

    @Test
    fun `what a long press on the icon offers leads to its place`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        val shortcuts = ShortcutManagerCompat.getDynamicShortcuts(app).sortedBy { it.rank }
        assertEquals(listOf("open", "compress", "jobs"), shortcuts.map { it.id })

        fun jump(at: Int) =
            compose.runOnUiThread {
                getInstrumentation().callActivityOnNewIntent(compose.activity, shortcuts[at].intent)
            }
        jump(1)
        shows("Choose files")
        jump(2)
        shows("Nothing is at work. What you extract or compress is shown here.")
        jump(0)
        shows("Download")
    }

    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `an ordinary file opens in another app, which may only read it`() {
        reader("Reader")
        begin { it.resolve("a.mp3").writeText("x") }
        press("a.mp3")
        waitForAnotherApp()
        assertNull(
            (app as CleanFolderApp)
                .desk.state.value.notice,
        )
        val sent = compose.runOnIdle { shadowOf(app).nextStartedActivity }
        assertEquals(Intent.ACTION_VIEW, sent.action)
        assertEquals(
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
            sent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION.inv() and 3,
        )
        assertTrue(sent.data.toString().startsWith("content://"))
    }

    /** An app that shows texts and plays sounds. */
    private fun reader(name: String) {
        val place = ComponentName("com.example.${name.lowercase()}", "Show")
        val phone = shadowOf(app.packageManager)
        phone.addActivityIfNotPresent(place).apply {
            exported = true
            nonLocalizedLabel = name
        }
        phone.addIntentFilterForActivity(
            place,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataType("text/plain")
                addDataType("audio/mpeg")
                addDataType("application/pdf")
            },
        )
    }

    @Test
    @Config(shadows = [SomePdf::class])
    fun `a PDF that is broken goes to another app, and nothing falls`() {
        reader("Reader")
        begin { it.resolve("a.pdf").writeText("broken") }
        press("a.pdf")
        press("Reader")
        waitForAnotherApp()
        assertEquals("application/pdf", shadowOf(app).nextStartedActivity.type)
    }

    @Test
    @Config(shadows = [SomePdf::class])
    fun `a PDF opens here, also from inside an archive, and Back leads to its folder`() {
        begin {
            it.resolve("a.pdf").writeText("one\ntwo")
            it.zip("Trip.zip", "b.pdf" to "one\ntwo\nthree".toByteArray())
        }
        press("a.pdf")
        showsPage("Page 1 of 2")
        compose.activityRule.scenario.recreate()
        showsPage("Page 1 of 2")
        back()
        shows("Download")
        press("Trip.zip")
        press("b.pdf")
        showsPage("Page 1 of 3")
        back()
        shows("b.pdf")
        assertEquals(setOf("a.pdf", "Trip.zip"), download.list()?.toSet())
    }

    private fun showsPage(name: String) =
        compose.waitUntil("$name is shown", 10_000) {
            compose.onAllNodes(hasContentDescription(name)).fetchSemanticsNodes().isNotEmpty()
        }

    /** Robolectric cannot read a real one. */
    @Implements(PhonePdf::class)
    class SomePdf {
        @Implementation
        fun open(
            file: File,
            @Suppress("UNUSED_PARAMETER") password: String?,
        ): Pdf = FakePdf(file.readLines().also { if (it.first() == "broken") throw IOException() })
    }

    private fun waitForAnotherApp() =
        compose.waitUntil(10_000) {
            compose.waitForIdle()
            shadowOf(app).peekNextStartedActivity() != null
        }

    private fun opened(): Intent {
        waitForAnotherApp()
        return shadowOf(app).nextStartedActivity
    }

    @Test
    fun `a touch on a file in an archive opens it, and nothing comes into the folder`() {
        reader("Reader")
        begin { it.zip("Trip.zip", "b/a.mp3" to "hello".toByteArray(), "c.txt" to ByteArray(3)) }
        press("Trip.zip")
        press("b")
        press("a.mp3")
        val sent = opened()
        assertEquals("com.example.reader", sent.component?.packageName)
        val seen = sent.data?.let { app.contentResolver.openInputStream(it) }?.use { it.reader().readText() }
        assertEquals("hello", seen)
        assertEquals(listOf("Trip.zip"), download.list()?.asList())
    }

    private fun pen(): EditText {
        fun find(view: View): EditText? =
            view as? EditText ?: (view as? ViewGroup)?.children?.firstNotNullOfOrNull(::find)
        compose.waitUntil(10_000) { compose.runOnUiThread { find(compose.activity.window.decorView) } != null }
        return checkNotNull(find(compose.activity.window.decorView))
    }

    private fun write(text: String) {
        val pen = pen()
        compose.runOnUiThread { pen.append(text) }
    }

    @Test
    fun `a text opens inside the app, a turn of the phone keeps it, and it is saved only with Save`() {
        val file = download.resolve("a.txt")
        begin { file.writeText("one") }
        press("a.txt")
        write(" two")
        shows("Save")
        compose.activityRule.scenario.recreate()
        shows("Save")
        assertEquals("one two", pen().text.toString())
        assertEquals("one", file.readText())
        press("Save")
        compose.waitUntil(10_000) {
            compose.waitForIdle()
            file.readText() == "one two"
        }
        back()
        shows("Download")
        press("a.txt")
        write(" three")
        shows("Save")
        back()
        shows("Save it first?")
        press("Do not save")
        shows("Download")
        assertEquals("one two", file.readText())
    }

    @Test
    fun `a text in a ZIP is changed inside the ZIP, after a question`() {
        begin { it.zip("Trip.zip", "b/a.txt" to "one".toByteArray(), "c.txt" to ByteArray(3)) }
        press("Trip.zip")
        press("b")
        press("a.txt")
        write(" two")
        press("Save")
        shows("Save in the archive?")
        press("Save")
        val archive = download.resolve("Trip.zip")
        compose.waitUntil(20_000) {
            compose.waitForIdle()
            ZipFile(archive).use { it.getInputStream(it.getEntry("b/a.txt")).reader().readText() } == "one two"
        }
        compose.waitUntil(10_000) { compose.onAllNodes(has("Save")).fetchSemanticsNodes().isEmpty() }
        back()
        shows("a.txt") // still in the folder of the archive
        assertEquals(listOf("Trip.zip"), download.list()?.asList())
    }

    @Test
    fun `an app that is chosen for always is used without a question, until it is removed in Settings`() {
        reader("Reader")
        reader("Writer")
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        hold("a.txt")
        touch("More")
        press("Open with")
        press("Always for .txt files")
        compose
            .onAllNodes(has("Writer"))
            .onFirst()
            .performScrollTo()
            .performClick()
        assertEquals("com.example.writer", opened().component?.packageName)
        touch("Stop choosing")
        press("a.txt")
        assertEquals("com.example.writer", opened().component?.packageName)
        settings()
        press("Apps that open files")
        val remove = hasContentDescription("Remove", substring = true)
        compose.waitUntil(10_000) {
            compose.onAllNodes(remove, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(remove, useUnmergedTree = true).performClick()
        shows("No app is chosen yet. Hold a file, touch Open with in the three dots, tick Always, and choose an app.")
    }

    @Test
    fun `nobody knows this file, so the person says what it is`() {
        begin { it.resolve("strange").writeBytes(byteArrayOf(0, 1, 2)) }
        press("strange")
        shows("What is this file?")
        reader("Reader")
        press("Text")
        press("Reader") // it is no text, so nothing can be shown here
        assertEquals("text/plain", opened().type)
    }

    private fun visit(
        file: File,
        name: String,
    ) {
        val link = "content://chat.app/$name".toUri()
        shadowOf(app.contentResolver).registerInputStreamSupplier(link) { file.inputStream() }
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(link, "application/zip")
        compose.runOnUiThread { getInstrumentation().callActivityOnNewIntent(compose.activity, intent) }
    }

    @Test
    fun `an archive from another app is shown opened, and its files come out in Download`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        settings()
        shows("Settings")
        visit(app.cacheDir.zip("mail.zip", "Trip/b.txt" to ByteArray(5)), "1")
        shows("b.txt")
        assertEquals(listOf("a.txt"), download.list()?.asList())
        touch("Extract")
        press("Extract")
        shows("archive files")
        assertEquals(5, download.resolve("archive files/Trip/b.txt").length())
    }

    @Test
    fun `something broken from another app says so`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        visit(app.cacheDir.resolve("bad").apply { writeText("no archive") }, "2")
        shows("This archive is broken, or it is another kind of file")
        shows("a.txt")
    }

    @Test
    fun `only links of other apps are taken`() {
        fun of(
            action: String,
            link: String,
        ) = app.linkIn(Intent(action).setData(link.toUri()).putExtra(Intent.EXTRA_STREAM, link.toUri()))
        assertEquals("content://chat.app/1".toUri(), of(Intent.ACTION_VIEW, "content://chat.app/1"))
        assertEquals("content://chat.app/1".toUri(), of(Intent.ACTION_SEND, "content://chat.app/1"))
        assertNull(of(Intent.ACTION_VIEW, "content://0@${app.packageName}.files/phone/a"))
        assertNull(of(Intent.ACTION_VIEW, "file:///data/data/${app.packageName}/files/halves"))
        assertNull(of(Intent.ACTION_MAIN, "content://chat.app/1"))
    }

    /** They are on the main screen. */
    private fun settings() {
        home()
        more("Settings")
    }

    private fun home() {
        back()
        shows("Recent")
    }

    @Test
    fun `a search finds an archive in a deep folder and opens it there`() {
        begin {
            it.resolve("a.txt").writeText("x")
            it.resolve("b/c").apply { mkdirs() }.zip("Holiday Trip.zip", "x.txt" to ByteArray(9))
        }
        shows("a.txt")
        touch("Search")
        compose.onNode(hasSetTextAction()).performTextInput("trip hol")
        press("Holiday Trip.zip")
        shows("Holiday Trip.zip")
        shows("x.txt")
        assertFalse(download.resolve("b/c/Holiday Trip").exists())
    }

    @Test
    fun `a search in an archive finds files in all its folders, and Back leaves only the search`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9), "b/c.txt" to ByteArray(7), "b/d/cc.txt" to ByteArray(7)) }
        press("Trip.zip")
        press("b")
        shows("c.txt")
        touch("Search")
        compose.onNode(hasSetTextAction()).performTextInput("A.")
        shows("a.txt")
        hold("a.txt")
        shows("1 chosen")
        back()
        shows("c.txt")
        shows("1 chosen")
    }

    /** The first one is chosen by a long press. After that a touch is enough. */
    private fun hold(name: String) {
        shows(name)
        compose.onAllNodes(has(name)).onLast().performTouchInput { longClick() }
    }

    /** An icon, or a tool or a button with its word. */
    private fun touch(name: String) =
        compose.onAllNodes(hasContentDescription(name) or has(name)).onLast().performClick()

    @Test
    fun `the three dots lead to the settings, and Back out of each screen again`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        settings()
        find("About")
        press("Licenses")
        press("unRAR")
        shows("unRAR")
        listOf("7-Zip-JBinding", "Source code", "Send feedback", "Clean phone").forEach {
            back()
            shows(it)
        }
    }

    @Test
    fun `the language changes at once, and the settings stay open`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        settings()
        press("Language")
        press("עברית")
        shows("הגדרות")
        press("שפה")
        press("כמו בטלפון")
        shows("Settings")
    }

    @Test
    fun `a new archive has the kind that was chosen, and the theme is kept`() {
        begin { it.resolve("a.txt").writeText("x") }
        shows("a.txt")
        settings()
        press("Compress as")
        press("7z")
        press("Theme")
        press("Dark")
        touch("Back")
        press("Downloads")
        hold("a.txt")
        touch("Compress")
        shows("a.7z")
        assertEquals(
            Appearance.DARK,
            SettingsStore(app)
                .state.value.appearance,
        )
    }

    @Test
    fun `with Ask each time, Extract asks for the place first`() {
        (app as CleanFolderApp).settings.change { it.copy(extracting = it.extracting.copy(to = ExtractTo.ASK)) }
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9)) }
        press("Trip.zip")
        extract()
        val asked = compose.runOnIdle { shadowOf(app).nextStartedActivity }
        assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, asked.action)
        assertFalse(download.resolve("Trip").exists())
    }

    @Test
    fun `an archive opens like a folder and says how big it is and becomes, and Back closes it where it was`() {
        begin {
            repeat(40) { n -> it.resolve("a$n.txt").writeText("x") }
            it.zip("Trip.zip", "a.txt" to ByteArray(3_000), "b.txt" to ByteArray(9_000))
        }
        shows("a1.txt")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(has("Trip.zip"))
        press("Trip.zip")
        shows("b.txt")
        compose.onNode(has("a39.txt")).assertDoesNotExist() // a page of its own
        val out = { size: String ->
            val said =
                SemanticsMatcher("$size when extracted") { node ->
                    node.config
                        .getOrNull(SemanticsProperties.ContentDescription)
                        .orEmpty()
                        .any { "$size when extracted" in it.filterNot(::isUnseen) }
                }
            compose.waitUntil(10_000) { compose.onAllNodes(said).fetchSemanticsNodes().isNotEmpty() }
        }
        out("12\u00A0KB")
        hold("b.txt")
        out("9\u00A0KB")
        back() // first only what was chosen
        out("12\u00A0KB")
        back()
        shows("Trip.zip")
        compose.onNode(has("a39.txt")).assertIsDisplayed()
    }

    @Test
    fun `the way up in an archive ends where it began`() {
        fun startOf(vararg paths: String) = Tree.startOf(Tree.of(contents(*paths)))
        val start = startOf("a/b/c.txt", "d.txt")
        assertEquals("a", above("a/b", start))
        assertEquals("", above("a", start))
        assertNull(above("", start))
        assertNull(above("Trip", startOf("Trip/1", "Trip/2")))
    }

    private fun more(what: String) {
        touch("More")
        press(what)
    }

    /** The tool in the bar, and then the page with the options. */
    private fun extract() {
        shows("a.txt")
        touch("Extract")
        shows("When a file is already there")
        press("Extract")
    }

    @Test
    fun `a chosen file in a ZIP is deleted after a question, and the ZIP gets another name`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9), "b.txt" to ByteArray(7)) }
        press("Trip.zip")
        shows("a.txt")
        hold("a.txt")
        shows("1 chosen")
        touch("Delete")
        shows("They are removed from Trip.zip. There is no undo.")
        press("Delete")
        shows("1 file was deleted.")
        more("Rename")
        compose.onNode(hasSetTextAction()).performTextInput(" of us")
        press("Rename")
        shows("Trip of us.zip")
        assertEquals(listOf("Trip of us.zip"), download.list()?.asList())
    }

    @Test
    fun `the three dots show only what can be done now`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9)) }
        shows("Trip.zip")
        compose.onNodeWithContentDescription("Delete").assertDoesNotExist() // nothing is chosen
        touch("More")
        listOf("New folder", "Add to favorites", "Refresh").forEach { shows(it) }
        listOf(
            "Search",
            "Jobs",
            "Settings",
            "Test",
            "Repair",
            "Convert",
            "Rename",
            "Open with",
            "Send",
            "Info",
        ).forEach {
            compose.onNodeWithText(it).assertDoesNotExist()
        }
        press("Refresh")
        press("Trip.zip")
        shows("a.txt")
        touch("More")
        listOf("Test", "Repair", "Convert", "Rename", "Send", "Info").forEach { shows(it) }
        compose.onNodeWithText("Open with").assertDoesNotExist()
    }

    @Test
    fun `a favorite folder is found again from another one`() {
        begin { it.resolve("Work/Deep").mkdirs() }
        press("Work")
        press("Deep")
        shows("Deep")
        more("Add to favorites")
        back()
        shows("Deep")
        back()
        shows("Work")
        home()
        find("Deep")
        compose.waitUntil(10_000) { here().folder?.name == "Deep" }
        more("Remove from favorites")
        home()
        compose.onNode(has("Deep")).assertDoesNotExist()
    }

    @Test
    fun `an open archive is converted from the three dots`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9)) }
        press("Trip.zip")
        shows("a.txt")
        more("Convert")
        press("7z")
        press("Convert")
        shows("Share the archive")
        assertTrue(download.resolve("Trip.zip").exists() && download.resolve("Trip.7z").exists())
    }

    @Test
    fun `chosen files of the phone are deleted after a question, and the others stay`() {
        begin {
            it.resolve("a.txt").writeText("x")
            it.resolve("b.txt").writeText("x")
        }
        hold("a.txt")
        touch("Delete")
        shows("Delete this file?")
        press("Delete")
        shows("1 item is in the bin now.")
        assertEquals(listOf("b.txt"), download.list()?.asList())
        home()
        find("Bin")
        shows("7 days left")
        hold("a.txt")
        press("Put back 1")
        shows("1 item is back in its place.")
        assertEquals(listOf("a.txt", "b.txt"), download.list()?.sorted())
    }

    @Test
    fun `chosen files come along into a new folder, are put down there, and Undo brings them back`() {
        begin { it.resolve("a.txt").writeText("x") }
        hold("a.txt")
        touch("Move")
        shows("Where to?")
        shows("Open a folder first")
        touch("New folder")
        compose.onNode(hasSetTextAction()).performTextInput("Work")
        press("Make")
        press("Move here")
        shows("1 item is in Work")
        assertEquals(listOf("a.txt"), download.resolve("Work").list()?.asList())
        press("Undo")
        shows("1 file is back in its place.")
        assertTrue(download.resolve("a.txt").exists())
    }

    @Test
    fun `many files get a new name, and all names are shown before`() {
        begin { folder ->
            listOf("x.txt", "y.txt").forEachIndexed { at, name ->
                folder.resolve(name).apply { writeText(name) }.setLastModified(1_700_000_000_000 + at * 60_000)
            }
        }
        hold("x.txt")
        press("y.txt")
        more("Rename")
        shows("x.txt")
        compose.onNodeWithText("Date").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("Trip")
        shows("Trip 2.txt")
        press("01, 02, 03")
        shows("Trip 02.txt")
        press("Rename 2 items")
        shows("Download") // back in the folder, and nothing is chosen
        shows("Trip 01.txt")
        assertEquals(listOf("Trip 01.txt", "Trip 02.txt"), download.list()?.sorted())
    }

    @Test
    fun `a touched photo is shown big, and a deleted one makes room for the next`() {
        begin { folder ->
            val photo = Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888)
            listOf("a.png", "b.png").forEach { name ->
                folder.resolve(name).outputStream().use { photo.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        press("a.png")
        compose.waitUntil(
            10_000,
        ) { compose.onAllNodes(hasContentDescription("Photo a.png")).fetchSemanticsNodes().any() }
        compose.activityRule.scenario.recreate()
        press("Delete")
        shows("Delete this file?")
        press("Delete")
        compose.waitUntil(
            10_000,
        ) { compose.onAllNodes(hasContentDescription("Photo b.png")).fetchSemanticsNodes().any() }
        press("Move")
        shows("Open a folder first") // it is in the tray, and still where it was
        assertEquals(listOf("b.png"), download.list()?.asList())
    }

    @Test
    fun `a kind of file opens on the page Clean phone, and what is deleted there is then in the bin`() {
        begin {
            it.resolve("a.mp4").writeBytes(ByteArray(3_000))
            it.resolve("b.txt").writeBytes(ByteArray(2_000))
        }
        shows("a.mp4")
        clean()
        down("Videos")
        shows("a.mp4")
        hold("a.mp4")
        press("Delete 1, 3\u00A0KB")
        press("Move to the bin")
        shows("1 item is in the bin now.")
        down("Empty") // the bin can go now
        shows("Delete this file?")
        press("Cancel")
        down("Documents")
        shows("b.txt")
        home()
    }

    private fun clean() {
        home()
        find("Clean phone")
        shows("can be free again")
    }

    /** On a list that draws only what is seen. */
    private fun down(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(has(text))
        press(text)
    }

    @Test
    fun `an empty folder is a leftover, and goes for good`() {
        val old = arrayOfNulls<File>(1)
        begin { old[0] = it.resolve("Old app").apply { mkdir() }.apply { setLastModified(1_000_000) } }
        shows("Old app")
        clean()
        down("Leftovers")
        press("Tick all")
        press("Delete 1")
        press("Delete for good")
        shows("Deleted.")
        assertEquals(false, checkNotNull(old[0]).exists())
    }

    @Test
    fun `the boxes are only there while a person chooses`() {
        begin { all -> listOf("a.txt", "b.txt").forEach { all.resolve(it).writeText("x") } }
        shows("b.txt")
        val boxes = { compose.onAllNodes(isToggleable()).fetchSemanticsNodes().size }
        assertEquals(0, boxes())
        hold("a.txt")
        shows("1 chosen")
        compose.onNode(has("Delete")).assertIsDisplayed()
        compose.onNodeWithContentDescription("Search").assertDoesNotExist()
        assertEquals(2, boxes())
        press("b.txt")
        shows("2 chosen")
        press("a.txt")
        press("b.txt")
        shows("Download")
        assertEquals(0, boxes())
    }

    @Test
    fun `a tool is only there when it has something to work on`() {
        begin {
            it.resolve("b.txt").writeText("x")
            it.zip("Trip.zip", "a.txt" to ByteArray(9))
        }
        val none = { names: List<String> ->
            names.forEach { compose.onNode(hasContentDescription(it) or has(it)).assertDoesNotExist() }
        }
        shows("b.txt")
        none(listOf("Compress", "Add", "Extract", "Copy", "Move", "Delete"))
        hold("b.txt")
        shows("1 chosen")
        compose.onNode(has("Compress")).assertIsDisplayed()
        none(listOf("Extract", "Search")) // nothing there can be extracted
        touch("Stop choosing")
        shows("Download")
        hold("Trip.zip")
        compose.onNode(has("Extract")).assertIsDisplayed()
        touch("Stop choosing")
        shows("Download")
        press("Trip.zip")
        shows("a.txt")
        listOf("Add", "Extract", "Search").forEach {
            compose.onNode(hasContentDescription(it) or has(it)).assertIsDisplayed()
        }
        none(listOf("Delete"))
    }

    @Test
    fun `what is chosen on the page is the usual way after Save as default`() {
        begin { it.zip("Trip.zip", "a.txt" to ByteArray(9)) }
        press("Trip.zip")
        shows("a.txt")
        touch("Extract")
        press("Skip it")
        press("Without folders")
        press("Save as default")
        shows("This is the default")
        val manner =
            SettingsStore(app)
                .state.value.extracting.manner
        assertEquals(Manner(Choice.SKIP, isFlat = true), manner)
    }

    @Test
    fun `the history leads back to where a person was`() {
        begin { it.resolve("Work").apply { mkdirs() }.zip("Trip.zip", "a.txt" to ByteArray(9)) }
        press("Work")
        press("Trip.zip")
        shows("a.txt")
        back()
        shows("Trip.zip")
        back()
        shows("Work")
        home()
        more("History")
        press("Trip.zip")
        shows("Trip.zip")
        shows("a.txt")
    }

    @Test
    fun `the benchmark goes on when the phone turns, and Stop brings the button home`() {
        begin(isHome = true) { }
        more("Benchmark")
        press("Start")
        shows("Compressing")
        compose.activityRule.scenario.recreate()
        shows("Compressing")
        press("Stop")
        shows("Start")
    }
}
