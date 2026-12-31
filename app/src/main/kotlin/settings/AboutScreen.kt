package com.cleanzip.app.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.BuildConfig
import com.cleanzip.app.R
import com.cleanzip.app.ui.Group
import com.cleanzip.app.ui.Logo
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

class AboutActions(
    val onSource: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onLicenses: () -> Unit = {},
    val onCrashes: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun AboutScreen(
    hasCrashed: Boolean,
    actions: AboutActions,
    hasNoBrowser: Boolean = false,
) = Page(stringResource(R.string.about), onBack = actions.onBack) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().lineBelow().padding(Space.l),
            Arrangement.spacedBy(Space.xs),
            Alignment.CenterHorizontally,
        ) {
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            Logo(Size.logo, Modifier.padding(bottom = Space.s))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), color = quiet)
            Text(stringResource(R.string.about_app), color = quiet, textAlign = TextAlign.Center)
        }
        Group(stringResource(R.string.the_app)) {
            Link(R.drawable.ic_code, stringResource(R.string.source_code), "GitHub", actions.onSource)
            val leaves = stringResource(R.string.what_leaves)
            PressRow(
                R.drawable.ic_shield,
                stringResource(R.string.privacy),
                value = leaves,
                onClick = actions.onPrivacy,
            )
            val some = parts.take(3).joinToString { together(it.name) }
            PressRow(R.drawable.ic_gavel, stringResource(R.string.licenses), value = some, onClick = actions.onLicenses)
        }
        Group(stringResource(R.string.problems)) {
            val found = stringResource(if (hasCrashed) R.string.one_report else R.string.none)
            PressRow(
                R.drawable.ic_warning,
                stringResource(R.string.crash_reports),
                value = found,
                onClick = actions.onCrashes,
            )
        }
        if (hasNoBrowser) NoBrowser()
    }
}

/** It leaves the app, and its arrow says so. */
@Composable
internal fun Link(
    @DrawableRes icon: Int,
    title: String,
    value: String? = null,
    onClick: () -> Unit,
) = PressRow(icon, title, value = value, end = R.drawable.ic_arrow_outward, onClick = onClick)

@Composable
internal fun NoBrowser() =
    Text(
        stringResource(R.string.no_browser),
        Modifier.padding(Space.l).semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
    )
