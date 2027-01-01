package com.cleanfolder.app.folders

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.CleanFolderApp
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.wayText
import java.io.File

/** /Phone/Download/Trip, and not /storage/emulated/0/Download/Trip. */
@Composable
fun wayTo(folder: File?): Way {
    val folders = (LocalContext.current.applicationContext as CleanFolderApp).folders
    val app = stringResource(R.string.app_name)
    if (folders.isGuest(folder)) {
        val from = stringResource(R.string.from_other_app)
        return Way(from, from)
    }
    val storage = folder?.let(folders::storageOf) ?: return Way(app, stringResource(R.string.storages))
    val first = stringResource(if (folders.isMain(storage)) R.string.phone else R.string.memory_card)
    val steps =
        folder.path
            .removePrefix(storage.path)
            .split('/')
            .filter { it.isNotEmpty() }
    val all = listOf(first) + steps
    return Way(all.last(), wayText(all), wayText(all.dropLast(1)).ifEmpty { null })
}
