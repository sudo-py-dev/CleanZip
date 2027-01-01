package com.cleanzip.app

import androidx.compose.ui.res.stringResource
import com.cleanzip.app.desk.Guarded
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.engine.Kept
import com.cleanzip.app.safe.CodeScreen
import com.cleanzip.app.safe.LockActions
import com.cleanzip.app.safe.LockScreen
import com.cleanzip.app.safe.NewPasswordScreen
import com.cleanzip.app.safe.SafeActions
import com.cleanzip.app.safe.SafeScreen
import com.cleanzip.app.ui.Look
import com.cleanzip.app.ui.Pictures
import org.junit.Test

/** The safe folder: made, locked and open. */
class SafePicturesTest(
    look: Look,
) : Pictures(look) {
    private fun kept(
        way: String,
        size: Long,
    ) = Kept(Scene.download.resolve(way), way, Scene.download, size, 1_798_000_000_000, isFolder = false)

    private val open =
        Guarded(
            isMade = true,
            kept =
                listOf(
                    kept("Passport.pdf", 2_000_000),
                    kept("Codes.txt", 8_000),
                    kept("IMG_100.jpg", 4_200_000),
                    kept("IMG_101.jpg", 4_200_000),
                    kept("Birthday.mp4", 1_200_000_000),
                    kept("Contracts/Flat.docx", 90_000),
                    kept("Contracts/Work.pdf", 400_000),
                ),
            canHaveFinger = true,
        )

    private fun safe(
        name: String,
        safe: Guarded,
        notice: Notice? = null,
    ) = draw(name) { SafeScreen(safe, notice, SafeActions()) }

    private fun lock(
        name: String,
        safe: Guarded,
    ) = draw(name) { LockScreen(safe, null, LockActions()) }

    @Test fun open() = safe("safe", open)

    @Test fun chosen() = safe("safe-chosen", open.copy(chosen = setOf("Codes.txt", "Contracts/Work.pdf")))

    @Test fun empty() = safe("safe-empty", Guarded(true, emptyList()), Notice.PutBack(2, 0))

    @Test fun folder() = safe("safe-folder", open.copy(way = "Contracts"), Notice.TakeOutFirst)

    @Test fun finger() = lock("safe-finger", Guarded(true, hasFinger = true))

    @Test fun locked() = lock("safe-locked", Guarded(true))

    @Test fun wrong() = lock("safe-wrong", Guarded(true, isWrong = true))

    @Test fun code() = draw("safe-code") { CodeScreen("ABCD-EFGH-JKMN-PQRS-TUVW-XYZ2", {}, {}) }

    private fun password(
        name: String,
        title: Int,
        about: Int,
        isForgotten: Boolean,
    ) = draw(name) {
        NewPasswordScreen(
            stringResource(title),
            stringResource(about),
            Guarded(),
            null,
            isForgotten,
            {},
            { _, _ -> },
            {},
        )
    }

    @Test fun make() = password("safe-make", R.string.safe_folder, R.string.safe_about, false)

    @Test fun forgotten() = password("safe-forgot", R.string.forgot_password, R.string.forgot_password_about, true)
}
