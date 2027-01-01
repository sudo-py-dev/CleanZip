package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Origin
import com.cleanfolder.app.engine.Stamp
import com.cleanfolder.app.engine.Texts
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.TextKind
import com.cleanfolder.app.write.Script
import java.io.File

/** How a text is when it opens: what is in the file, or what was written the last time and not saved. */
internal class FirstLook(
    private val texts: Texts,
    private val drafts: Drafts,
    private val folders: Folders,
    private val opened: () -> Opened?,
) {
    /** [way] is where it stands in the open archive. True: something that was not saved is on the page again. */
    fun read(
        file: File,
        way: String?,
        isFixed: Boolean,
    ): Pair<Written, Boolean> {
        val goal = goalOf(file, way)
        val paper = texts.read(file).let { if (isFixed) it.fixed() else it }
        val draft = if (paper.canWrite) drafts.find(goal.origin)?.takeIf { it != paper.text } else null
        val script = if (paper.canWrite) Script(draft ?: paper.text, paper.text) else Script("")
        val kind = TextKind.of(goal.name) ?: TextKind.PLAIN
        val isReading = !paper.canWrite || (kind.hasReading && paper.text.isNotBlank())
        return Written(file, goal, kind, paper, script, isReading) to (draft != null)
    }

    private fun goalOf(
        file: File,
        way: String?,
    ): Goal {
        val opened = opened()
        val contents = opened?.inside?.contents
        if (way == null || contents == null) return Goal.OnPhone(file, Origin(file.path, Stamp(file)))
        val isOwn = !folders.isGuest(opened.item.parentFile) && opened.item == contents.file
        // It would stand beside the old one when the phone gave it another name
        val isOne = way.substringAfterLast('/') == file.name && contents.files.count { it.way == way } == 1
        val origin = Origin("${opened.item.path}//$way", Stamp(opened.item))
        return Goal.InArchive(opened.item, way, isOwn && isOne && contents.format != null, origin)
    }
}
