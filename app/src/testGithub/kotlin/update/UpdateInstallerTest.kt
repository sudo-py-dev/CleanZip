package com.cleanfolder.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class UpdateInstallerTest {
    private val app = RuntimeEnvironment.getApplication()
    private val saved = app.getSharedPreferences("test", Context.MODE_PRIVATE)
    private val new = Release("9.0.0", emptyList())
    private val file = ByteArray(1_000_000) { it.toByte() }
    private var opened = 0 // why: counts the downloads
    private var size = file.size.toLong() // why: a test lets the internet end too early

    @Before
    fun allow() = shadowOf(app.packageManager).setCanRequestPackageInstalls(true)

    private fun TestScope.installer() =
        UpdateInstaller(app, this, saved, StandardTestDispatcher(testScheduler)) {
            opened++
            Download(size, file.inputStream())
        }

    private fun answer(
        status: Int,
        question: Intent? = null,
    ) {
        app.sendBroadcast(
            Intent(app.answerAction)
                .setPackage(app.packageName)
                .putExtra(PackageInstaller.EXTRA_STATUS, status)
                .putExtra(Intent.EXTRA_INTENT, question),
        )
        ShadowLooper.idleMainLooper()
    }

    private val sessions get() = app.packageManager.packageInstaller.mySessions.size

    @Test
    fun `nothing is downloaded before Android allows it`() =
        runTest {
            shadowOf(app.packageManager).setCanRequestPackageInstalls(false)
            val installer = installer()
            installer.start(new)
            runCurrent()
            assertEquals(Getting.NotAllowed, installer.state.value)
            installer.resume(new)
            runCurrent()
            assertEquals(0, opened)
        }

    @Test
    fun `once it is allowed the update begins by itself, also when the app had to start again`() =
        runTest {
            shadowOf(app.packageManager).setCanRequestPackageInstalls(false)
            installer().start(new)
            allow()
            val again = installer()
            again.resume(new)
            runCurrent()
            assertEquals(Getting.Asking, again.state.value)
            again.stop()
            again.resume(new)
            runCurrent()
            assertEquals("Only once", 1, opened)
        }

    @Test
    fun `the whole file goes to Android, and Android's question is shown`() =
        runTest {
            val installer = installer()
            installer.start(new)
            runCurrent()
            assertEquals(Getting.Asking, installer.state.value)
            answer(PackageInstaller.STATUS_PENDING_USER_ACTION, Intent("question"))
            assertEquals("question", shadowOf(app).nextStartedActivity.action)
            installer.showQuestion()
            assertEquals("Show again", "question", shadowOf(app).nextStartedActivity.action)
            answer(PackageInstaller.STATUS_FAILURE_ABORTED)
            assertNull("The person said no", installer.state.value)
        }

    @Test
    fun `a file that ends too early, or that Android refuses, says that it did not work`() =
        runTest {
            val installer = installer()
            size += 1
            installer.start(new)
            runCurrent()
            assertEquals(Getting.Failed, installer.state.value)
            size -= 1
            installer.start(new)
            runCurrent()
            answer(PackageInstaller.STATUS_FAILURE_CONFLICT)
            assertEquals(Getting.Failed, installer.state.value)
        }

    @Test
    fun `no internet says so, and Stop leaves nothing on the phone`() =
        runTest {
            val offline =
                UpdateInstaller(app, this, saved, StandardTestDispatcher(testScheduler)) { throw IOException() }
            offline.start(new)
            runCurrent()
            assertEquals(Getting.Failed, offline.state.value)
            val installer = installer()
            installer.start(new)
            installer.stop()
            runCurrent()
            assertNull(installer.state.value)
            assertEquals(0, sessions)
        }
}
