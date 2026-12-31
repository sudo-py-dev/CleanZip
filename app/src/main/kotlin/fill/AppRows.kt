package com.cleanzip.app.fill

import android.graphics.Bitmap
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.files.AppUse
import com.cleanzip.app.opening.AppIcon
import com.cleanzip.app.opening.iconOf
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.SideButton
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The apps by their size. Before the person allowed to see it, the offer to do so. */
internal fun LazyListScope.apps(
    filled: Filled,
    actions: FillActions,
) {
    val apps = filled.apps
    if (apps == null) {
        item("allow apps") { Allow(actions.onAllowApps, Modifier.animateItem()) }
        return
    }
    items(apps, key = { "app ${it.id}" }) { AppRow(it, actions.onApp, Modifier.animateItem()) }
}

@Composable
private fun Allow(
    onAllow: () -> Unit,
    modifier: Modifier,
) = Column(
    modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .lineBelow()
        .padding(Space.l),
    Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(R.string.usage_about), style = MaterialTheme.typography.bodyMedium)
    SideButton(R.drawable.ic_shield, stringResource(R.string.usage_allow), onAllow)
}

@Composable
private fun AppRow(
    app: AppUse,
    onPress: (String) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val icon by produceState<Bitmap?>(null, app.id) {
        value = withContext(Dispatchers.IO) { context.iconOf(app.id) }
    }
    ThingRow(
        { icon?.let { AppIcon(it) } ?: PlainIcon(R.drawable.ic_android, KindColors.app) },
        app.name,
        stringResource(R.string.app_sizes, sizeText(app.size), sizeText(app.cache)),
        modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .lineBelow()
            .clickable { onPress(app.id) },
    )
}
