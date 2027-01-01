package com.cleanfolder.app.fill

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.files.AppUse
import com.cleanfolder.app.opening.AppIcon
import com.cleanfolder.app.opening.iconOf
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.SideButton
import com.cleanfolder.app.ui.SoftButton
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppActions(
    /** To the page of this app in Android. */
    val onApp: (String) -> Unit = {},
    /** Android asks the person, and removes it. */
    val onRemove: (String) -> Unit = {},
    /** To the page of Android where the person allows to see how big each app is. */
    val onAllow: () -> Unit = {},
)

/** The apps by their size. Before the person allowed to see it, the offer to do so. */
internal fun LazyListScope.apps(
    apps: List<AppUse>?,
    actions: AppActions,
) {
    if (apps == null || apps.any { it.size == null }) {
        item("allow apps") { Allow(actions.onAllow, Modifier.animateItem()) }
    }
    items(apps.orEmpty(), key = { "app ${it.id}" }) { AppRow(it, actions, Modifier.animateItem()) }
}

@Composable
private fun Allow(
    onAllow: () -> Unit,
    modifier: Modifier,
) = Column(
    modifier
        .fillMaxWidth()
        .padding(Space.l),
    Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(R.string.usage_about), style = MaterialTheme.typography.bodyMedium)
    SideButton(R.drawable.ic_shield, stringResource(R.string.usage_allow), onAllow)
}

@Composable
private fun AppRow(
    app: AppUse,
    actions: AppActions,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val icon by produceState<Bitmap?>(null, app.id) {
        value = withContext(Dispatchers.IO) { context.iconOf(app.id) }
    }
    ThingRow(
        { icon?.let { AppIcon(it) } ?: PlainIcon(R.drawable.ic_android, KindColors.app) },
        app.name,
        app.size?.let { stringResource(R.string.app_sizes, sizeText(it), sizeText(app.cache)) },
        modifier
            .clickable { actions.onApp(app.id) },
        end =
            if (app.canGo) {
                {
                    val remove = stringResource(R.string.remove_app)
                    val press = { actions.onRemove(app.id) }
                    // Big letters need the room for the size
                    if (LocalDensity.current.fontScale >= BIG_TEXT) {
                        IconAction(R.drawable.ic_delete, remove, onClick = press)
                    } else {
                        SoftButton(remove, press, Modifier.padding(end = Space.l))
                    }
                }
            } else {
                null
            },
    )
}
