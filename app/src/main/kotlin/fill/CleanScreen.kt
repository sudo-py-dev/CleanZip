package com.cleanzip.app.fill

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.FillLine
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.home.gliding
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.theme.Space

/** What can go, a card for each thing. It opens in its place, and nothing goes by itself. */
@Composable
fun CleanScreen(
    filled: Filled,
    notice: Notice?,
    actions: FillActions,
) = Page(
    stringResource(R.string.clean_phone),
    onBack = actions.onBack,
    end = { IconAction(R.drawable.ic_refresh, stringResource(R.string.refresh), onClick = actions.onAgain) },
    foot = { FillFoot(filled, notice, actions.onDelete) },
) { modifier ->
    val list = rememberLazyListState()
    val boxes = boxesOf(filled.chosen.isNotEmpty())
    val cards = cardsOf(filled, actions)
    LaunchedEffect(filled.open) {
        val at = cards.indexOfFirst { it.line != null && it.line == filled.open }
        if (at >= 0) list.showFrom(at + 1)
    }
    LazyColumn(modifier, list) {
        item("head") { CleanHead(filled, actions) }
        cards.forEach { card ->
            item(card.key) { CardOf(card, card.line != null && card.line == filled.open, Modifier.animateItem()) }
            if (card.line != null && card.line == filled.open) inCard(card.line, filled, actions, boxes)
        }
        if (!filled.fill.isDone) item("counting") { Counting(filled.fill.files) }
        item("end") { Spacer(Modifier.height(Space.l)) }
    }
}

private fun LazyListScope.inCard(
    line: FillLine,
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    if (line == FillLine.Doubles) return doubles(filled, actions, boxes)
    if ((line as? FillLine.Can)?.spare?.isSafe == true) {
        item("tick all") {
            val title = stringResource(R.string.tick_all)
            val place = Modifier.lineBelow().animateItem()
            PressRow(R.drawable.ic_select_all, title, place, control = {}, onClick = actions.onTickAll)
        }
    }
    files(filled, actions, boxes)
}

/** The big number, and below it how full the phone is. That leads to what it is full of. */
@Composable
private fun CleanHead(
    filled: Filled,
    actions: FillActions,
) = Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainer).lineBelow()) {
    Column(Modifier.fillMaxWidth().padding(Space.l, Space.l, Space.l, Space.none)) {
        Text(
            gliding(filled.free),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            stringResource(R.string.can_be_free),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    val storages = Modifier.fillMaxWidth().clickable(onClick = actions.onOther).padding(Space.l)
    Column(storages, Arrangement.spacedBy(Space.m)) { FullBar(filled, sharesOf(filled)) }
}
