package com.cleanfolder.app.desk

import kotlinx.coroutines.flow.MutableStateFlow

/** What the person says when an archive does not open by itself. */
class Answering internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val opening: Opening,
    private val visiting: Visiting,
) {
    /** The person typed it. It is tried at once. */
    fun unlock(
        typed: String,
        keeps: Boolean = false,
    ) {
        opening.password = typed
        now.ask(null)
        val opened = now.value.opened ?: return
        if (keeps) opening.keep(opened.item, typed)
        opening.goOn(opened)
    }

    /** No password, no huge archive: back to the list. */
    fun leaveQuestion() {
        now.ask(null)
        if (now.value.opened?.inside == null) opening.close()
        visiting.leave()
    }

    /** The person knows that it becomes huge. */
    fun allowHuge() = now.ask(null).also { opening.allow() }
}
