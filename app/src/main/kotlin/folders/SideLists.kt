package com.cleanzip.app.folders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.Group
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.NameRow
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import java.io.File

/** The folders that a person keeps, in the menu on the side. */
@Composable
internal fun Favorites(
    side: Side,
    actions: SideActions,
    go: (File) -> () -> Unit,
) {
    var isChanging by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    val hasSome = side.favorites.isNotEmpty()
    val end = @Composable {
        val icon = if (isChanging) R.drawable.ic_check else R.drawable.ic_edit
        val text = stringResource(if (isChanging) R.string.done else R.string.change_favorites)
        IconAction(icon, text) { isChanging = !isChanging }
    }
    Group(stringResource(R.string.favorites), if (hasSome) end else null) {
        Column(Modifier.animateContentSize(Motion.calm())) {
            side.favorites.forEach { (folder, way) ->
                val remove = stringResource(R.string.remove, short(way.name))
                val control =
                    @Composable { if (isChanging) IconAction(R.drawable.ic_close, remove) { actions.onRemove(folder) } }
                NameRow(R.drawable.ic_star, way.name, control = control, place = way.above, onClick = go(folder))
            }
        }
        if (!hasSome) Quiet(stringResource(R.string.no_favorites))
        if (side.here != null) {
            val add = stringResource(R.string.add_this_folder)
            PressRow(R.drawable.ic_add_circle, add, control = {}, onClick = actions.onAdd)
        }
    }
}

/** Where the person was last. */
@Composable
internal fun Recent(
    places: List<Pair<File, Way>>,
    go: (File) -> () -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(true) } // why: the same
    val end = @Composable {
        val icon = if (isOpen) R.drawable.ic_fold else R.drawable.ic_unfold
        IconAction(icon, stringResource(if (isOpen) R.string.hide else R.string.show)) { isOpen = !isOpen }
    }
    Group(stringResource(R.string.history), if (places.isEmpty()) null else end) {
        if (places.isEmpty()) Quiet(stringResource(R.string.no_history))
        AnimatedVisibility(isOpen) {
            Column {
                places.forEach { (place, way) ->
                    NameRow(R.drawable.ic_history, way.name, control = {}, place = way.above, onClick = go(place))
                }
            }
        }
    }
}

@Composable
private fun Quiet(text: String) =
    Text(
        text,
        Modifier.padding(Space.l, Space.s),
        MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
