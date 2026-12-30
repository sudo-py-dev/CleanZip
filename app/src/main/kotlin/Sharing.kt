package com.cleanzip.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.cleanzip.app.access.tryToOpen
import java.io.File

/** Another app shows the file. It may read this one file, and nothing else. False when no app can. */
fun Context.show(file: File): Boolean {
    val uri = shared(file) ?: return false
    return tryToOpen(Intent(Intent.ACTION_VIEW).setDataAndType(uri, typeOf(file)).mayRead())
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
    return tryToOpen(Intent.createChooser(send.setType(typeOf(files.first())).mayRead(), null))
}

private fun Intent.mayRead() = addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

private fun typeOf(file: File) =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"

private fun Context.shared(file: File): Uri? =
    try {
        FileProvider.getUriForFile(this, "$packageName.files", file)
    } catch (_: IllegalArgumentException) {
        null // a storage in a place that Android does not usually use
    }
