package com.cleanfolder.app.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Home
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.givesWay
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

private class Tile(
    val name: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    /** Null: it is not known yet. */
    val fact: String?,
    val onPress: () -> Unit,
)

/** Two beside each other, all equally wide. */
@Composable
internal fun Tiles(
    home: Home,
    bin: Long?,
    actions: HomeActions,
) {
    val sight = home.sight
    val kinds =
        (Group.entries - Group.RECENT).map { group ->
            val size = sight?.let { gliding(it.sizes[group] ?: 0) }
            Tile(stringResource(group.text), group.icon, group.color, size) { actions.onGroup(group) }
        }
    val downloads = sight?.let { gliding(it.downloads) }
    val apps =
        when {
            home.appSize != null -> gliding(home.appSize)
            sight != null -> pluralStringResource(R.plurals.app_count, home.apps, home.apps)
            else -> null
        }
    val all =
        listOf(
            Tile(
                stringResource(R.string.downloads),
                R.drawable.ic_download,
                KindColors.cache,
                downloads,
                actions.onDownloads,
            ),
        ) + kinds +
            Tile(stringResource(R.string.apps), R.drawable.ic_apps, KindColors.app, apps, actions.onApps) +
            Tile(
                stringResource(R.string.bin),
                R.drawable.ic_delete,
                KindColors.apps,
                bin?.let { gliding(it) } ?: stringResource(R.string.is_empty),
                actions.onBin,
            )
    Column(Modifier.padding(horizontal = Space.l), Arrangement.spacedBy(Space.s)) {
        all.chunked(2).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                line.forEach { OneTile(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OneTile(
    tile: Tile,
    modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    val place =
        modifier
            .givesWay(touch)
            .clip(RoundedCornerShape(Corner.card))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(touch, LocalIndication.current, role = Role.Button, onClick = tile.onPress)
            .heightIn(min = Size.tile)
    // Big letters need the whole width
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        Column(place.padding(Space.m), Arrangement.Center) {
            PlainIcon(tile.icon, tile.color)
            Words(tile)
        }
    } else {
        Row(place.padding(Space.l, Space.s), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
            PlainIcon(tile.icon, tile.color)
            Words(tile, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Words(
    tile: Tile,
    modifier: Modifier = Modifier,
) = Column(modifier) {
    val style = MaterialTheme.typography.bodyLarge
    // A name with smaller letters takes the same line, so all tiles are equally high
    val line = with(LocalDensity.current) { style.lineHeight.toDp() }
    Text(
        tile.name,
        Modifier.height(line).wrapContentHeight(unbounded = true),
        autoSize = TextAutoSize.StepBased(SMALLEST, style.fontSize, 1.sp),
        maxLines = 1,
        style = style,
    )
    // The place is kept, so nothing moves when it is known
    Text(
        tile.fact ?: "\u00A0",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private val SMALLEST = 10.sp
