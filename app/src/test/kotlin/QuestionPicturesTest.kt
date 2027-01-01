package com.cleanfolder.app

import com.cleanfolder.app.crash.CrashScreen
import com.cleanfolder.app.desk.Question
import com.cleanfolder.app.desk.QuestionActions
import com.cleanfolder.app.desk.QuestionDialog
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Test

/** The dialogs, and the screen after a crash. */
class QuestionPicturesTest(
    look: Look,
) : Pictures(look) {
    private fun ask(
        name: String,
        question: Question,
    ) = draw(name) { QuestionDialog(question, QuestionActions()) }

    @Test fun password() = ask("password", Question.Password(wasWrong = false))

    @Test fun passwordKept() =
        draw("password-kept") {
            QuestionDialog(Question.Password(wasWrong = false), QuestionActions(onSaved = {}, canKeep = true))
        }

    @Test fun wrongPassword() = ask("password-wrong", Question.Password(wasWrong = true))

    @Test fun sameName() = ask("same-name", Question.SameName("IMG_101.jpg") {})

    @Test fun huge() = ask("huge", Question.Huge(4_800_000_000_000))

    @Test fun delete() = ask("delete", Question.Change("Invoices.zip", 0, 3, false) {})

    @Test fun copyWithout() = ask("copy-without", Question.Change("Trip.rar", 0, 3, true) {})

    @Test fun copyWith() = ask("copy-with", Question.Change("Trip.rar", 2, 0, true) {})

    @Test fun crash() = draw("crash") { CrashScreen("App: 0.0.1 (1)\nAndroid: 15 (API 35)", {}, {}) { true } }
}
