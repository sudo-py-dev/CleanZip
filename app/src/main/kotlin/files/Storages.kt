package com.cleanfolder.app.files

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File

/** The inner storage, then memory cards and USB sticks that are in now. */
fun Context.storages(): List<File> {
    val main = Environment.getExternalStorageDirectory()
    // Each storage has a folder for this app, and only its start is the storage
    val all = getExternalFilesDirs(null).filterNotNull().map { File(it.path.substringBefore("/Android/data/")) }
    return (listOf(main) + all).distinct().filter { it.isDirectory }
}

/**
 * Android's folder picker gives an id and not a path: `primary:Download/Taxes`, or `1A2B-3C4D:Photos` on a card.
 * Null for a place that has no path, such as a cloud.
 */
fun pathOf(
    id: String,
    storages: List<File>,
): File? {
    val name = id.substringBefore(':')
    val storage = if (name == "primary") storages.firstOrNull() else storages.find { it.name == name }
    return storage?.resolve(id.substringAfter(':', ""))?.takeIf { it.isDirectory }
}

fun Context.pathOf(folder: Uri): File? {
    if (folder.authority != "com.android.externalstorage.documents") return null
    return pathOf(DocumentsContract.getTreeDocumentId(folder), storages())
}
