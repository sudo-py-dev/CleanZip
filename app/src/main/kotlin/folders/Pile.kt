package com.cleanfolder.app.folders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.ui.theme.Space
import java.io.File

/** The first files, one on the other like photos on a table. */
@Composable
internal fun Pile(files: List<File>) =
    Box(Modifier.padding(end = Space.s, bottom = Space.xs)) {
        files.take(MOST).asReversed().forEachIndexed { n, file ->
            val back = files.size.coerceAtMost(MOST) - 1 - n
            Box(Modifier.offset(Space.s * back, Space.xs * back)) {
                val kind = if (file.isDirectory) Kind.FOLDER else Kind.of(file)
                FaceIcon(kind, if (kind == Kind.FOLDER || kind == Kind.ARCHIVE) null else faceOf(file.name, file))
            }
        }
    }

private const val MOST = 3
