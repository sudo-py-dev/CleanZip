package com.cleanzip.app.home

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.Way
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.NameRow
import com.cleanzip.app.ui.Page
import java.io.File

/** Where the person was last, the newest first. */
@Composable
fun HistoryScreen(
    /** Null while nobody looked if they are still there. */
    places: List<Pair<File, Way>>?,
    onGo: (File) -> Unit,
    onBack: () -> Unit,
) = Page(stringResource(R.string.history), onBack = onBack, isWide = true) { modifier ->
    when {
        places == null -> Unit
        places.isEmpty() -> Message(R.drawable.ic_history, stringResource(R.string.no_history), modifier)
        else ->
            LazyColumn(modifier) {
                items(places, key = { it.first.path }) { (place, way) ->
                    val icon = if (Kind.of(way.name) == Kind.ARCHIVE) R.drawable.ic_archive else R.drawable.ic_folder
                    NameRow(icon, way.name, control = {}, Modifier.animateItem(), place = way.above) { onGo(place) }
                }
            }
    }
}
