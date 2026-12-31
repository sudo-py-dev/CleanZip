package com.cleanzip.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleanzip.app.BuildConfig
import com.cleanzip.app.R
import com.cleanzip.app.ui.EnglishText
import com.cleanzip.app.ui.Logo
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

class UpdateActions(
    val onUpdate: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onQuestion: () -> Unit = {},
    val onBrowser: () -> Unit = {},
    val onLater: () -> Unit = {},
    val onIgnore: () -> Unit = {},
)

/** The whole way of an update, in one place. Closing it is "Later". A download is only ended with its button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(
    release: Release,
    getting: Getting?,
    actions: UpdateActions,
) = ModalBottomSheet(
    onDismissRequest = actions.onLater,
    sheetState =
        rememberBottomSheetState(
            SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    sheetGesturesEnabled = getting == null,
    shape = RoundedCornerShape(topStart = Corner.sheet, topEnd = Corner.sheet),
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = { Box(Modifier.size(Size.touchMin), Alignment.Center) { BottomSheetDefaults.DragHandle() } },
    properties =
        ModalBottomSheetProperties(
            shouldDismissOnBackPress = getting == null,
            shouldDismissOnClickOutside = getting == null,
        ),
) {
    Column(
        Modifier.padding(horizontal = Space.xl).padding(bottom = Space.l),
        Arrangement.spacedBy(Space.xl),
    ) {
        Title(release)
        // The buttons stay, also when the news are long
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (getting == null || getting is Getting.Loading) News(release.news) else Words(getting)
        }
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
            Buttons(getting, actions)
        }
    }
}

@Composable
private fun Title(release: Release) =
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
        Logo(Size.mainButton)
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                stringResource(R.string.update_app),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer,
            ) {
                Text(
                    stringResource(
                        R.string.update_from_to,
                        BuildConfig.VERSION_NAME.substringBefore('-'),
                        release.version,
                    ),
                    Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }

@Composable
private fun News(news: List<String>) =
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(R.string.update_news),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        news.ifEmpty { listOf(stringResource(R.string.update_no_news)) }.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                val colors = MaterialTheme.colorScheme
                Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.secondary) {
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(Size.icon).padding(Space.xs))
                }
                EnglishText(it, Modifier.weight(1f), MaterialTheme.typography.bodyLarge)
            }
        }
    }

@Composable
private fun Words(getting: Getting) =
    Text(
        stringResource(
            when (getting) {
                Getting.NotAllowed -> R.string.update_allow
                Getting.Asking -> R.string.update_asking
                else -> R.string.update_did_not_work
            },
        ),
        style = MaterialTheme.typography.bodyLarge,
    )
