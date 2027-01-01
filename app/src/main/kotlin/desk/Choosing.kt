package com.cleanfolder.app.desk

import com.cleanfolder.app.inside.Node
import kotlinx.coroutines.flow.MutableStateFlow

/** Which files of the open archive are chosen. */
class Choosing internal constructor(
    private val desk: MutableStateFlow<DeskState>,
) {
    /** All files of [node] at once, or none of them. */
    fun turn(node: Node) {
        val opened = desk.value.opened?.takeIf { it.work == null } ?: return
        val files = node.files.toSet()
        val chosen = if (opened.chosen.containsAll(files)) opened.chosen - files else opened.chosen + files
        desk.change(opened.item) { it.copy(chosen = chosen) }
    }

    fun none() = desk.value.opened?.let { opened -> desk.change(opened.item) { it.copy(chosen = emptySet()) } }
}
