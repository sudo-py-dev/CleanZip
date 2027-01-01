package com.cleanzip.app.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleanzip.app.R
import com.cleanzip.app.desk.Home
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.files.Group
import com.cleanzip.app.files.Item
import com.cleanzip.app.folders.Storage
import com.cleanzip.app.folders.Way
import com.cleanzip.app.ui.Buttons
import com.cleanzip.app.ui.ControlShape
import com.cleanzip.app.ui.LineIcon
import com.cleanzip.app.ui.Lines
import com.cleanzip.app.ui.NameRow
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import java.io.File

/** The places that are not counted with the files. */
class Around(
    val storages: List<Storage> = emptyList(),
    val favorites: List<Pair<File, Way>> = emptyList(),
    /** How much is in the bin, or null when it is empty. */
    val bin: Long? = null,
)

class HomeActions(
    val onSide: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onItem: (Item) -> Unit = {},
    val onGroup: (Group) -> Unit = {},
    val onDownloads: () -> Unit = {},
    val onApps: () -> Unit = {},
    val onBin: () -> Unit = {},
    val onClean: () -> Unit = {},
    val onFolder: (File) -> Unit = {},
)

/** The first screen: what is new, every kind of file, room for more, and the places. */
@Composable
fun HomeScreen(
    home: Home,
    around: Around,
    notice: Notice?,
    actions: HomeActions,
    /** What runs now. */
    jobs: (@Composable () -> Unit)? = null,
) = Page(
    stringResource(R.string.app_name),
    bar = { SearchBar(actions) },
    foot = {
        if (notice != null) Buttons { NoticeLine(notice) }
        jobs?.invoke()
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        val recent = home.sight?.recent
        Part(stringResource(R.string.recent)) {
            if (!recent.isNullOrEmpty()) {
                SeeAll { actions.onGroup(Group.RECENT) }
            }
        }
        RecentFiles(recent, actions.onItem)
        Part(stringResource(R.string.list_of_files))
        Tiles(home, around.bin, actions)
        CleanLine(home.free, actions.onClean)
        if (around.favorites.isNotEmpty()) {
            Part(stringResource(R.string.favorites))
            around.favorites.forEach { (folder, way) ->
                NameRow(R.drawable.ic_star, way.name, control = {}, place = way.above) { actions.onFolder(folder) }
            }
        }
        Part(stringResource(R.string.places))
        around.storages.forEach { StorageRow(it) { actions.onFolder(it.folder) } }
        Spacer(Modifier.height(Space.l))
    }
}

@Composable
private fun Part(
    title: String,
    end: @Composable () -> Unit = {},
) = Row(
    Modifier.fillMaxWidth().heightIn(min = Size.touchMin).padding(horizontal = Space.l),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically,
) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    end()
}

/** It ends where the pictures below it do. */
@Composable
private fun SeeAll(onPress: () -> Unit) =
    Box(
        Modifier.sizeIn(Size.touchMin, Size.touchMin).clickable(role = Role.Button, onClick = onPress),
        Alignment.CenterEnd,
    ) {
        Text(
            stringResource(R.string.see_all),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelLarge,
        )
    }

/** It only looks like a field. A touch leads to the page with the real one. */
@Composable
private fun SearchBar(actions: HomeActions) =
    Surface(color = MaterialTheme.colorScheme.primary) {
        val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        Column(Modifier.fillMaxWidth().windowInsetsPadding(top), horizontalAlignment = Alignment.CenterHorizontally) {
            val ink = MaterialTheme.colorScheme.onPrimary
            Surface(
                actions.onSearch,
                Modifier.padding(Space.l, Space.s, Space.l, Space.m).fillMaxWidth(),
                shape = ControlShape,
                color = ink.copy(alpha = VEIL),
                contentColor = ink,
            ) {
                Row(Modifier.heightIn(min = Size.touchMin), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Lines.MENU, stringResource(R.string.menu), actions.onSide)
                    Text(
                        stringResource(R.string.search_all),
                        Modifier.weight(1f).padding(horizontal = Space.xs),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Icon(painterResource(R.drawable.ic_search), null, Modifier.padding(horizontal = Space.m))
                }
            }
        }
    }

private const val VEIL = 0.16f
