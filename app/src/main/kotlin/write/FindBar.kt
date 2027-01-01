package com.cleanfolder.app.write

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.SearchField
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** All places of [word]. [pulse] goes up when the text is another one. */
@Composable
internal fun rememberFound(
    word: String?,
    pulse: Int,
    text: () -> String,
): State<List<Int>> =
    produceState(emptyList(), word, pulse) {
        if (word.isNullOrEmpty()) {
            value = emptyList()
            return@produceState
        }
        delay(WAIT_MILLIS)
        val now = text()
        value = withContext(Dispatchers.Default) { findAll(now, word) }
    }

/** The word to search, how often it is there, and the way from one to the next. */
@Composable
internal fun FindBar(
    word: String,
    /** How many there are, and which one is shown. */
    count: Int,
    now: Int,
    onWord: (String) -> Unit,
    onNow: (Int) -> Unit,
    onClose: () -> Unit,
    /** Otherwise more can come. */
    isDone: Boolean = true,
) = Column(Modifier.fillMaxWidth().padding(Space.xs, Space.s)) {
    Box(Modifier.padding(horizontal = Space.m)) {
        SearchField(word, stringResource(R.string.search_word), onWord, onClose)
    }
    if (word.isEmpty()) return@Column
    val about =
        when {
            count == 0 && !isDone -> stringResource(R.string.is_searching)
            count == 0 -> stringResource(R.string.nothing_found)
            else -> stringResource(R.string.place_of, now + 1, count)
        }
    Row(Modifier.fillMaxWidth().heightIn(min = Size.touchMin), Arrangement.Center, Alignment.CenterVertically) {
        if (count > 0) {
            IconAction(R.drawable.ic_fold, stringResource(R.string.last_one)) { onNow((now + count - 1) % count) }
        }
        Text(about, Modifier.padding(horizontal = Space.m), style = MaterialTheme.typography.bodyMedium)
        if (count > 0) {
            IconAction(R.drawable.ic_down, stringResource(R.string.next_one)) { onNow((now + 1) % count) }
        }
    }
}

private const val WAIT_MILLIS = 150L
