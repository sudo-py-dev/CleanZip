package com.cleanfolder.app.desk

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.R
import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.MainButton
import com.cleanfolder.app.ui.Sheet
import com.cleanfolder.app.ui.hasRoom
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.ui.together

/** What the person said. [isForGood]: the bin turns red. */
private class Yes(
    val isForGood: Boolean,
    val go: () -> Unit,
)

/** The files stand in the bin. After a yes they fall in, the lid closes, and only then the work begins. */
@Composable
internal fun DeleteSheet(
    question: Question.Delete,
    onLeave: () -> Unit,
) {
    var yes by remember(question) { mutableStateOf<Yes?>(null) } // why: Compose keeps it in here
    var last by remember(question) { mutableStateOf<(() -> Unit)?>(null) } // why: Compose keeps it in here
    val fall = remember(question) { Falling() }
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val isSeen = hasRoom() && !isBig // the words need the place of the picture
    LaunchedEffect(yes) {
        val said = yes ?: return@LaunchedEffect
        if (isSeen) fall.run()
        last = said.go
    }
    val isAsking = yes == null && last == null
    Sheet(onLeave, canClose = isAsking, last) {
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(Space.s),
            Alignment.CenterHorizontally,
        ) {
            if (isSeen) BinStage(question.things, fall, isRed = yes?.isForGood ?: question.isForGood)
            Words(question)
        }
        // The buttons keep their color, and a second touch does nothing
        Answers(question, isWide = !isBig, onYes = { if (isAsking) yes = it }) { if (isAsking) last = onLeave }
    }
}

@Composable
private fun Words(question: Question.Delete) {
    val things = question.things
    val one = things.singleOrNull()
    Text(
        when {
            one == null -> pluralStringResource(R.plurals.delete_items, things.size, things.size)
            one.kind == Kind.FOLDER -> stringResource(R.string.delete_folder)
            else -> stringResource(R.string.delete_file)
        },
        Modifier.padding(top = Space.s).semantics { heading() },
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall,
    )
    // On a line of its own, so a long one neither breaks nor turns the question around
    if (one != null) {
        Text(
            together(one.name),
            overflow = TextOverflow.MiddleEllipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    question.size?.let { Text(sizeText(it), color = quiet, style = MaterialTheme.typography.bodyLarge) }
    Text(
        when {
            question.archive != null -> stringResource(R.string.delete_about, short(question.archive))
            question.goForGood != null -> pluralStringResource(R.plurals.bin_or_gone, Bin.DAYS, Bin.DAYS)
            !question.isForGood -> pluralStringResource(R.plurals.into_bin, Bin.DAYS, Bin.DAYS)
            question.hasFolders -> stringResource(R.string.delete_with_folders)
            else -> stringResource(R.string.delete_from_phone)
        },
        color = quiet,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** Two stand beside each other when they have the room. Three are below each other, the safe one first. */
@Composable
private fun Answers(
    question: Question.Delete,
    isWide: Boolean,
    onYes: (Yes) -> Unit,
    onNo: () -> Unit,
) {
    val goForGood = question.goForGood
    val go = { onYes(Yes(question.isForGood, question.go)) }
    if (goForGood == null && isWide) {
        Row(Modifier.padding(top = Space.xl), Arrangement.spacedBy(Space.m)) {
            NoButton(onNo, Modifier.weight(1f))
            RedButton(R.string.delete, Modifier.weight(1f), go)
        }
    } else {
        Column(Modifier.padding(top = Space.xl), Arrangement.spacedBy(Space.s)) {
            if (goForGood == null) {
                RedButton(R.string.delete, onPress = go)
            } else {
                MainButton(R.drawable.ic_delete, stringResource(R.string.move_to_bin), go)
                RedButton(R.string.delete_for_good) { onYes(Yes(isForGood = true, goForGood)) }
            }
            NoButton(onNo)
        }
    }
}

@Composable
private fun RedButton(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme.run { ButtonDefaults.buttonColors(errorContainer, onErrorContainer) }
    MainButton(R.drawable.ic_delete, stringResource(text), onPress, modifier, colors = colors)
}

@Composable
private fun NoButton(
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme.run { ButtonDefaults.buttonColors(secondaryContainer, secondary) }
    MainButton(R.drawable.ic_close, stringResource(R.string.cancel), onPress, modifier, colors = colors)
}
