package com.cleanfolder.app.extract

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Course
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Manner
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.Beside
import com.cleanfolder.app.ui.ControlShape
import com.cleanfolder.app.ui.Group
import com.cleanfolder.app.ui.KindIcon
import com.cleanfolder.app.ui.MainButton
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.PlaceOf
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.RadioRow
import com.cleanfolder.app.ui.SideButton
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.TickRow
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.softCard
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** What comes out. */
class Load(
    /** Of the first archive. */
    val name: String,
    val archives: Int = 1,
    /** Null: nobody has looked into them yet. */
    val files: Int? = null,
    /** When extracted, or of the archives themselves when [files] is not known. */
    val size: Long = 0,
)

/** Where it goes. */
class Goal(
    /** Null: the person is asked. */
    val path: String?,
    /** The folder is not there yet. */
    val isNew: Boolean = false,
    val free: Long? = null,
)

class ExtractActions(
    val onCourse: (Course) -> Unit = {},
    val onBrowse: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Where the files go, and how. It is asked each time, unless Settings say otherwise. */
@Composable
fun ExtractScreen(
    load: Load,
    goal: Goal,
    course: Course,
    /** What is chosen here is what Settings say already. */
    isSaved: Boolean,
    actions: ExtractActions,
    notice: Notice? = null,
) = Page(
    stringResource(R.string.extract),
    onBack = actions.onBack,
    bottom = {
        notice?.let { NoticeLine(it) }
        Beside(
            {
                val icon = if (isSaved) R.drawable.ic_check else R.drawable.ic_settings
                val text = stringResource(if (isSaved) R.string.is_default else R.string.save_default)
                SideButton(icon, text, actions.onSave, it, enabled = !isSaved)
            },
            { MainButton(R.drawable.ic_extract, stringResource(R.string.extract), actions.onStart, it) },
        )
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        What(load)
        Group(stringResource(R.string.goes_to)) { Where(goal, load.archives, actions.onBrowse) }
        Group(stringResource(R.string.when_there)) { Clash(course, actions.onCourse) }
        Group(stringResource(R.string.more)) { More(course, actions.onCourse) }
    }
}

@Composable
private fun What(load: Load) {
    val count = load.archives
    val fact =
        if (load.files != null) {
            val files = pluralStringResource(R.plurals.files, load.files, load.files)
            "$files \u00B7 ${stringResource(R.string.size_when_out, sizeText(load.size))}"
        } else {
            sizeText(load.size)
        }
    ThingRow(
        { KindIcon(Kind.ARCHIVE) },
        if (count == 1) load.name else pluralStringResource(R.plurals.archives, count, count),
        fact,
        Modifier.softCard(),
    )
}

@Composable
private fun Where(
    goal: Goal,
    archives: Int,
    onBrowse: () -> Unit,
) = Row(
    Modifier.fillMaxWidth().heightIn(min = Size.rowSmall).padding(horizontal = Space.l),
    Arrangement.spacedBy(Space.m),
    Alignment.CenterVertically,
) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.width(Size.lead)) { PlainIcon(R.drawable.ic_folder_open, colors.secondary) }
    Column(Modifier.weight(1f)) {
        val style = MaterialTheme.typography.bodyLarge
        if (goal.path == null) Text(stringResource(R.string.ask_place), style = style)
        if (goal.path != null) PlaceOf(goal.path, style = style, color = colors.onSurface)
        val about =
            when {
                goal.path == null -> null
                archives > 1 -> stringResource(R.string.each_own_folder)
                else -> stringResource(if (goal.isNew) R.string.is_new_folder else R.string.is_old_folder)
            }
        val free = goal.free?.let { stringResource(R.string.is_free, sizeText(it)) }
        val text = listOfNotNull(about, free).joinToString(" \u00B7 ")
        if (text.isNotEmpty()) {
            Text(text, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    FilledTonalButton(
        onBrowse,
        Modifier.heightIn(min = Size.touchMin),
        shape = ControlShape,
        contentPadding = PaddingValues(horizontal = Space.l),
    ) { Text(stringResource(R.string.browse)) }
}

@Composable
private fun Clash(
    course: Course,
    onCourse: (Course) -> Unit,
) = Column(Modifier.selectableGroup()) {
    val choices =
        listOf(null to R.string.ask_me, Choice.REPLACE to R.string.replace_it, Choice.SKIP to R.string.skip_it)
    choices.forEach { (choice, text) ->
        RadioRow(stringResource(text), course.manner.clash == choice) {
            onCourse(course.copy(manner = course.manner.copy(clash = choice)))
        }
    }
}

@Composable
private fun More(
    course: Course,
    onCourse: (Course) -> Unit,
) {
    val manner = course.manner
    val turn = { new: Manner -> onCourse(course.copy(manner = new)) }
    TickRow(stringResource(R.string.keep_broken), manner.keepsBroken, stringResource(R.string.keep_broken_about)) {
        turn(manner.copy(keepsBroken = it))
    }
    TickRow(stringResource(R.string.without_folders), manner.isFlat, stringResource(R.string.without_folders_about)) {
        turn(manner.copy(isFlat = it))
    }
    TickRow(stringResource(R.string.show_when_done), course.showsFiles) { onCourse(course.copy(showsFiles = it)) }
}
