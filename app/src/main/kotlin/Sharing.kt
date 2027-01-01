package com.cleanfolder.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.cleanfolder.app.access.tryToOpen
import com.cleanfolder.app.opening.typeByName
import java.io.File

/** This [app] shows the file. It may read this one file, and nothing else. False when it cannot. */
fun Context.show(
    file: File,
    type: String,
    app: String,
): Boolean {
    val uri = shared(file) ?: return false
    val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).mayRead()
    return tryToOpen(view.setComponent(ComponentName.unflattenFromString(app)))
}

/** Sends an archive, with all of its parts, to an app that the person chooses. */
fun Context.send(files: List<File>): Boolean {
    val uris = files.mapNotNull(::shared)
    if (uris.isEmpty()) return false
    val send =
        if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
    return tryToOpen(Intent.createChooser(send.setType(typeByName(files.first().name) ?: "*/*").mayRead(), null))
}

private fun Intent.mayRead() = addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

private fun Context.shared(file: File): Uri? =
    try {
        FileProvider.getUriForFile(this, "$packageName.files", file)
    } catch (_: IllegalArgumentException) {
        null // a storage in a place that Android does not usually use
    }
