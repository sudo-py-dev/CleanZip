package com.cleanfolder.app.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Found
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Wanted
import com.cleanfolder.app.home.text
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.ChipLine
import com.cleanfolder.app.ui.LateLoading
import com.cleanfolder.app.ui.LocalWanted
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.Part
import com.cleanfolder.app.ui.PlaceOf
import com.cleanfolder.app.ui.SearchBar
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.roomBelow
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText

class SearchActions(
    val onType: (String) -> Unit = {},
    val onEverywhere: (Boolean) -> Unit = {},
    /** Null: every kind. */
    val onGroup: (Group?) -> Unit = {},
    val onItem: (Item) -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Files and folders by their names, below the folder where the person was, or on the whole phone. */
@Composable
fun SearchScreen(
    found: Found,
    /** The name of the folder. */
    place: String,
    /** The newest files, until something is written. */
    recent: List<Item>,
    notice: Notice?,
    actions: SearchActions,
) = Page(
    stringResource(R.string.search),
    bar = {
        val hint =
            if (found.isEverywhere) {
                stringResource(R.string.search_all)
            } else {
                stringResource(R.string.search_in, short(place))
            }
        SearchBar(found.text, hint, actions.onType, actions.onBack)
    },
    bottom = notice?.let { { NoticeLine(it) } },
    isWide = true,
) { modifier ->
    Column(modifier) {
        ChipLine(kinds(), found.group, actions.onGroup)
        if (found.folder != null) Where(found.isEverywhere, short(place), actions.onEverywhere)
        CompositionLocalProvider(LocalWanted provides Wanted(found.text)) {
            Results(found, recent, actions, Modifier.weight(1f))
        }
    }
}

@Composable
private fun kinds(): List<Pair<Group?, String>> =
    listOf(null to stringResource(R.string.all_kinds)) +
        (Group.entries - Group.RECENT).map { it to stringResource(it.text) }

/** Where it looks, and a touch to look in the other place. */
@Composable
private fun Where(
    isEverywhere: Boolean,
    place: String,
    onEverywhere: (Boolean) -> Unit,
) {
    val everywhere = stringResource(R.string.everywhere)
    if (isEverywhere) {
        Part(everywhere, stringResource(R.string.only_in, place)) { onEverywhere(false) }
    } else {
        Part(place, everywhere) { onEverywhere(true) }
    }
}

@Composable
private fun Results(
    found: Found,
    recent: List<Item>,
    actions: SearchActions,
    modifier: Modifier,
) {
    val isAsked = found.text.isNotBlank()
    val items = if (isAsked) found.items else recent
    when {
        items.isNotEmpty() ->
            LazyColumn(modifier, contentPadding = roomBelow()) {
                if (!isAsked && found.folder == null) item { Part(stringResource(R.string.recent)) }
                items(items, key = { it.file.path }) { FoundRow(it, Modifier.animateItem()) { actions.onItem(it) } }
                if (isAsked && found.hasMore) item { Centered { PlaceOf(stringResource(R.string.too_many)) } }
            }
        found.isBusy -> Centered(modifier) { LateLoading(stringResource(R.string.searching)) }
        !isAsked -> Message(R.drawable.ic_search, stringResource(R.string.search_about), modifier)
        else -> Message(R.drawable.ic_search, stringResource(R.string.nothing_found), modifier)
    }
}

/** How big it is, and where. */
@Composable
private fun FoundRow(
    item: Item,
    modifier: Modifier,
    onClick: () -> Unit,
) = ThingRow(
    { FaceIcon(item.kind, if (item.hasFace) faceOf(item.file.name, item.file) else null) },
    item.file.name,
    fact = null,
    modifier.clickable(onClick = onClick),
    under = {
        Row {
            val size = item.amount.takeIf { !item.isFolder && LocalListing.current.hasSizes }
            if (size != null) {
                Text(
                    "${sizeText(size)} \u00B7 ",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PlaceOf(wayTo(item.file.parentFile).path, Modifier.weight(1f))
        }
    },
)
