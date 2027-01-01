package com.cleanfolder.app.opening

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.NameLine
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.Sheet
import com.cleanfolder.app.ui.TickRow
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.ui.together
import java.io.File

/** With which app does a file open? */
data class Asked(
    val name: String,
    /** Null in Settings, where the question is about all files with this ending. */
    val file: File?,
    val type: String? = null,
    /** None: the person says what the file is. */
    val apps: List<OpenerApp> = emptyList(),
    val hasNoApp: Boolean = false,
    /** The app that always opens such files now. */
    val chosen: String? = null,
)

class OpenActions(
    /** The second is true for always. */
    val onApp: (OpenerApp, Boolean) -> Unit = { _, _ -> },
    /** The file is of this type. */
    val onType: (String) -> Unit = {},
    /** None of these apps. */
    val onOther: () -> Unit = {},
    val onClose: () -> Unit = {},
)

@Composable
fun OpenSheet(
    asked: Asked,
    actions: OpenActions,
) = Sheet(actions.onClose) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        val title = if (asked.apps.isEmpty()) R.string.what_is_it else R.string.open_with
        Text(
            stringResource(title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        NameLine(if (asked.file == null) ".${endingOf(asked.name)}" else asked.name, quiet())
        if (asked.apps.isEmpty()) Types(asked.hasNoApp, actions.onType) else TheApps(asked, actions)
    }
}

@Composable
private fun quiet() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun TheApps(
    asked: Asked,
    actions: OpenActions,
) {
    var isAlways by rememberSaveable { mutableStateOf(asked.chosen != null) } // why: Compose keeps it in here
    val ending = endingOf(asked.name)
    // It stands before the apps, because a touch on an app opens the file at once
    if (ending != null && asked.file != null) {
        val always = stringResource(R.string.always_for, together(".$ending"))
        TickRow(always, isAlways, inset = Space.none) { isAlways = it }
    }
    asked.apps.forEach { app ->
        val about = stringResource(R.string.opens_now).takeIf { app.name == asked.chosen }
        Choice({ AppIcon(app.icon) }, app.label, about) { actions.onApp(app, isAlways || asked.file == null) }
    }
    if (asked.file == null) return
    Choice({ PlainIcon(R.drawable.ic_file, quiet()) }, stringResource(R.string.other_kind), null, actions.onOther)
}

@Composable
private fun Types(
    hasNoApp: Boolean,
    onType: (String) -> Unit,
) {
    val about = stringResource(if (hasNoApp) R.string.no_app_about else R.string.what_about)
    Text(about, Modifier.padding(vertical = Space.s), style = MaterialTheme.typography.bodyLarge)
    Type.entries.forEach { type ->
        val icon = @Composable { PlainIcon(type.icon, MaterialTheme.colorScheme.secondary) }
        Choice(icon, stringResource(type.word), null) { onType(type.type) }
    }
}

private enum class Type(
    val type: String,
    @param:DrawableRes val icon: Int,
    val word: Int,
) {
    LETTERS(TEXT, R.drawable.ic_description, R.string.as_text),
    PICTURE("image/*", R.drawable.ic_image, R.string.as_picture),
    SOUND("audio/*", R.drawable.ic_music, R.string.as_sound),
    VIDEO("video/*", R.drawable.ic_movie, R.string.as_video),
}

@Composable
private fun Choice(
    icon: @Composable () -> Unit,
    text: String,
    about: String?,
    onClick: () -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .heightIn(min = Size.rowSmall)
        .padding(vertical = Space.xs),
    Arrangement.spacedBy(Space.l),
    Alignment.CenterVertically,
) {
    Box(Modifier.size(Size.badge), Alignment.Center) { icon() }
    Column(Modifier.weight(1f)) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (about != null) Text(about, color = quiet(), style = MaterialTheme.typography.bodyMedium)
    }
}
