package com.cleanzip.app.write

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.SearchField
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.theme.Space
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
) = Column(Modifier.fillMaxWidth().lineBelow().padding(Space.xs, Space.s)) {
    Box(Modifier.padding(horizontal = Space.m)) {
        SearchField(word, stringResource(R.string.search_word), onType = onWord)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (count > 0) {
            IconAction(R.drawable.ic_fold, stringResource(R.string.last_one)) { onNow((now + count - 1) % count) }
            IconAction(R.drawable.ic_down, stringResource(R.string.next_one)) { onNow((now + 1) % count) }
        }
        val about =
            when {
                word.isEmpty() -> ""
                count == 0 && !isDone -> stringResource(R.string.is_searching)
                count == 0 -> stringResource(R.string.nothing_found)
                else -> stringResource(R.string.place_of, now + 1, count)
            }
        Text(about, Modifier.weight(1f).padding(horizontal = Space.m), style = MaterialTheme.typography.bodyMedium)
        IconAction(R.drawable.ic_close, stringResource(R.string.close_search), onClick = onClose)
    }
}

private const val WAIT_MILLIS = 150L
