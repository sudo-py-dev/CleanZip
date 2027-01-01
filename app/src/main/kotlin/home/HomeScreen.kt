package com.cleanfolder.app.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Home
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.folders.Way
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.NameRow
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.Part
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.theme.Space
import java.io.File

/** The places that are not counted with the files. */
class Around(
    val storages: List<Storage> = emptyList(),
    val favorites: List<Pair<File, Way>> = emptyList(),
    /** How much is in the bin, or null when it is empty. */
    val bin: Long? = null,
)

class HomeActions(
    val onSearch: () -> Unit = {},
    val onItem: (Item) -> Unit = {},
    val onGroup: (Group) -> Unit = {},
    val onDownloads: () -> Unit = {},
    val onApps: () -> Unit = {},
    val onSafe: () -> Unit = {},
    val onBin: () -> Unit = {},
    val onClean: () -> Unit = {},
    val onFolder: (File) -> Unit = {},
    val menu: HomeMenu = HomeMenu(),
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
    bar = { HomeBar(actions.onSearch, actions.menu) },
    foot = {
        if (notice != null) Buttons { NoticeLine(notice) }
        jobs?.let { Buttons(it) }
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        val recent = home.sight?.recent
        val seeAll = stringResource(R.string.see_all).takeIf { !recent.isNullOrEmpty() }
        Part(stringResource(R.string.recent), seeAll) { actions.onGroup(Group.RECENT) }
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
        PressRow(
            R.drawable.ic_lock,
            stringResource(R.string.safe_folder),
            value = stringResource(R.string.safe_line),
            onClick = actions.onSafe,
        )
        Spacer(Modifier.height(Space.l))
    }
}
