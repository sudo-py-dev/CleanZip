package com.cleanzip.app.fill

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.FillLine
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.files.Item
import com.cleanzip.app.home.BigFace
import com.cleanzip.app.opening.hasPreview
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.SoftButton
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** One thing that can go. */
internal class Card(
    val key: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    val title: Int,
    val about: Int,
    /** Null: it is not known. */
    val size: Long?,
    /** Null: it does not open. */
    val line: FillLine?,
    val button: Int,
    /** Some of its files, to know them by sight. */
    val faces: List<Item> = emptyList(),
    val onPress: () -> Unit,
)

/** Only what is there. First what goes with one touch. */
internal fun cardsOf(
    filled: Filled,
    actions: FillActions,
): List<Card> {
    if (!filled.fill.isDone) return emptyList()
    val cache =
        actions.onCache?.takeIf { filled.isPhone }?.let {
            val color = KindColors.cache
            Card(
                "cache",
                R.drawable.ic_cache,
                color,
                R.string.cache,
                R.string.cache_about,
                filled.cache,
                null,
                R.string.clear,
                onPress = it,
            )
        }
    val size = filled.fill.bin
    val bin =
        Card(
            "bin",
            R.drawable.ic_delete,
            KindColors.apps,
            R.string.bin,
            R.string.bin_waits,
            size,
            null,
            R.string.empty_it,
            onPress = actions.onEmptyBin,
        ).takeIf { size > 0 }
    val files =
        Can.entries.mapNotNull { can ->
            val items = filled.itemsOf(can.line)
            val isDoubles = can.line == FillLine.Doubles
            if (items.isEmpty() && !isDoubles) return@mapNotNull null
            val waste = if (isDoubles) filled.twins?.sumOf { it.waste } else items.sumOf { it.amount ?: 0 }
            val button = if (filled.open == can.line) R.string.close_it else R.string.look
            val seen = if (isDoubles) filled.twins.orEmpty().map { it.items.first() } else items
            val faces = seen.filter { hasPreview(it.file.name) }.take(FACES)
            Card(can.name, can.icon, can.color, can.title, can.about, waste, can.line, button, faces) {
                actions.onTurn(can.line)
            }
        }
    return listOfNotNull(cache, bin) + files
}

@Composable
internal fun CardOf(
    card: Card,
    isOpen: Boolean,
    modifier: Modifier,
) = Surface(
    modifier.padding(Space.l, Space.m, Space.l, Space.none).fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(Modifier.clickable(onClick = card.onPress).padding(Space.m)) {
        val isBig = LocalDensity.current.fontScale >= BIG_TEXT
        val number = card.size?.let { sizeText(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(Size.badge), Alignment.Center) { PlainIcon(card.icon, card.color) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(card.title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(card.about),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (isBig && number != null) Text(number, style = MaterialTheme.typography.titleMedium)
            }
            if (!isBig && number != null) Text(number, style = MaterialTheme.typography.titleMedium)
        }
        val seen = card.faces.takeUnless { isOpen || it.isEmpty() }
        Row(Modifier.fillMaxWidth().padding(top = Space.s), Arrangement.spacedBy(Space.s), Alignment.Bottom) {
            seen?.forEach { BigFace(it, Modifier.size(Size.face).clip(RoundedCornerShape(Corner.preview))) }
            Spacer(Modifier.weight(1f))
            SoftButton(stringResource(card.button), card.onPress)
        }
    }
}

private const val FACES = 3
