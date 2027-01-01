package com.cleanzip.app.folders

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.Group
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowsCard
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.launch
import java.io.File
import com.cleanzip.app.files.Space as Room

class Storage(
    val folder: File,
    val name: String,
    val isCard: Boolean,
    val space: Room?,
)

/** What the menu on the side shows. */
class Side(
    val storages: List<Storage>,
    /** How much is in the bin, or null when it is empty. */
    val bin: String? = null,
    /** How much room is left on the phone. */
    val free: String? = null,
    val favorites: List<Pair<File, Way>> = emptyList(),
    /** The open folder, when it is no favorite yet. */
    val here: Way? = null,
    /** Null: the person does not want it to be kept. */
    val history: List<Pair<File, Way>>? = null,
)

class SideActions(
    /** A folder or an archive. */
    val onGo: (File) -> Unit = {},
    val onRefresh: () -> Unit = {},
    /** Null on the main screen, where nothing is above. */
    val onUp: (() -> Unit)? = null,
    val onTop: (() -> Unit)? = null,
    /** To the main screen. Null: it is here. */
    val onHome: (() -> Unit)? = null,
    val onClean: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onHelp: () -> Unit = {},
    val onBin: () -> Unit = {},
    val onFill: () -> Unit = {},
    val onAdd: () -> Unit = {},
    val onRemove: (File) -> Unit = {},
)

/** The menu comes from the side over [content], and goes as soon as it leads somewhere. */
@Composable
fun WithSide(
    drawer: DrawerState,
    side: Side,
    actions: SideActions,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { drawer.close() } }
    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                Modifier.widthIn(max = Size.side),
                RectangleShape,
                MaterialTheme.colorScheme.background,
                windowInsets = WindowInsets(0),
            ) { Menu(side, actions, close) }
        },
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen, // at the edge a swipe means Back
        content = content,
    )
    BackHandler(drawer.isOpen, close)
}

@Composable
private fun Menu(
    side: Side,
    actions: SideActions,
    onClose: () -> Unit,
) {
    val then = { act: () -> Unit ->
        {
            onClose()
            act()
        }
    }
    val go = { place: File -> then { actions.onGo(place) } }
    Column {
        TopIcons(actions, then)
        val low = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start)
        Column(Modifier.verticalScroll(rememberScrollState()).windowInsetsPadding(low)) {
            Group(stringResource(R.string.places)) {
                actions.onHome?.let { home ->
                    PressRow(
                        R.drawable.ic_home,
                        stringResource(R.string.main_screen),
                        control = {},
                        onClick = then(home),
                    )
                }
                side.storages.forEach {
                    val icon = if (it.isCard) R.drawable.ic_sd_card else R.drawable.ic_phone
                    PressRow(
                        icon,
                        it.name,
                        value = it.space?.let { usedText(it) },
                        control = {},
                        onClick = go(it.folder),
                    )
                }
                PressRow(
                    R.drawable.ic_delete,
                    stringResource(R.string.bin),
                    value = side.bin ?: stringResource(R.string.is_empty),
                    control = {},
                    onClick = then(actions.onBin),
                )
                PressRow(
                    R.drawable.ic_broom,
                    stringResource(R.string.clean_phone),
                    control = {},
                    onClick = then(actions.onClean),
                )
                PressRow(
                    R.drawable.ic_fill,
                    stringResource(R.string.fill),
                    value = side.free,
                    control = {},
                    onClick = then(actions.onFill),
                )
            }
            Favorites(side, actions, go)
            if (side.history != null) Recent(side.history, go)
            RowsCard {
                val settings = stringResource(R.string.settings)
                PressRow(R.drawable.ic_settings, settings, control = {}, onClick = then(actions.onSettings))
            }
        }
    }
}

@Composable
private fun TopIcons(
    actions: SideActions,
    then: (() -> Unit) -> () -> Unit,
) = Surface(color = MaterialTheme.colorScheme.primary) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start)
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(top)
            .heightIn(min = Size.bar)
            .padding(horizontal = Space.xs),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically,
    ) {
        Small(R.drawable.ic_refresh, R.string.refresh, then(actions.onRefresh))
        actions.onUp?.let { Small(R.drawable.ic_up, R.string.up, then(it)) }
        actions.onTop?.let { Small(R.drawable.ic_top, R.string.top, then(it)) }
        Small(R.drawable.ic_help, R.string.help, then(actions.onHelp))
    }
}

@Composable
private fun Small(
    @DrawableRes icon: Int,
    text: Int,
    onClick: () -> Unit,
) = IconAction(icon, stringResource(text), onClick = onClick)
