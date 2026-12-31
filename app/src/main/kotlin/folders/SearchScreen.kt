package com.cleanzip.app.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Found
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.files.Item
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.Chips
import com.cleanzip.app.ui.LateLoading
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.SearchField
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.theme.Space

class SearchActions(
    val onType: (String) -> Unit = {},
    val onEverywhere: (Boolean) -> Unit = {},
    val onItem: (Item) -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Files and folders by their names, below the folder where the person was, or on the whole phone. */
@Composable
fun SearchScreen(
    found: Found,
    /** The name of the folder. */
    place: String,
    notice: Notice?,
    actions: SearchActions,
) = Page(
    stringResource(R.string.search),
    onBack = actions.onBack,
    bottom = notice?.let { { NoticeLine(it) } },
    isWide = true,
) { modifier ->
    Column(modifier) {
        val top = Modifier.fillMaxWidth().lineBelow().padding(Space.l, Space.s)
        Column(top, Arrangement.spacedBy(Space.s)) {
            SearchField(found.text, onType = actions.onType)
            if (found.folder != null) {
                val choices = listOf(false to short(place), true to stringResource(R.string.everywhere))
                Chips(choices, found.isEverywhere, actions.onEverywhere)
            }
        }
        Results(found, actions, Modifier.weight(1f))
    }
}

@Composable
private fun Results(
    found: Found,
    actions: SearchActions,
    modifier: Modifier,
) = when {
    found.items.isNotEmpty() ->
        LazyColumn(modifier) {
            items(found.items, key = { it.file.path }) { FoundRow(it, Modifier.animateItem()) { actions.onItem(it) } }
            if (found.hasMore) item { Centered { PlaceOf(stringResource(R.string.too_many)) } }
        }
    found.isBusy -> Centered(modifier) { LateLoading(stringResource(R.string.searching)) }
    found.text.isBlank() -> Message(R.drawable.ic_search, stringResource(R.string.search_about), modifier)
    else -> Message(R.drawable.ic_search, stringResource(R.string.nothing_found), modifier)
}

@Composable
private fun FoundRow(
    item: Item,
    modifier: Modifier,
    onClick: () -> Unit,
) = ThingRow(
    { FaceIcon(item.kind, if (item.hasFace) faceOf(item.file.name, item.file) else null) },
    item.file.name,
    factOf(item),
    modifier.lineBelow().clickable(onClick = onClick),
    under = { PlaceOf(wayTo(item.file.parentFile).path) },
)
