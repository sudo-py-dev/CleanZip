package com.cleanfolder.app.view

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.textOf
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.LineIcon
import com.cleanfolder.app.ui.Lines
import com.cleanfolder.app.ui.givesWay
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** The name can be read on any picture, because it gets dark behind it. */
@Composable
internal fun ViewBar(
    item: Item,
    at: Int,
    count: Int,
    canChange: Boolean,
    actions: ViewActions,
) = Row(
    Modifier
        .fillMaxWidth()
        .background(Brush.verticalGradient(listOf(KindColors.shade, Color.Transparent)))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        .padding(horizontal = Space.xs)
        .padding(bottom = Space.l),
    verticalAlignment = Alignment.CenterVertically,
) {
    LineIcon(Lines.BACK, stringResource(R.string.back), actions.onBack)
    Column(Modifier.weight(1f).padding(horizontal = Space.s)) {
        Text(short(item.file.name), style = MaterialTheme.typography.titleMedium, maxLines = 2)
        val place = if (count > 1) stringResource(R.string.place_of, at + 1, count) else null
        val about = listOfNotNull(place, item.amount?.let { sizeText(it) }).joinToString(" · ")
        Text(about, style = MaterialTheme.typography.bodySmall)
    }
    val openWith = actions.onOpenWith ?: return@Row
    DotsMenu { then ->
        MenuLine(R.drawable.ic_apps, R.string.open_with, then(openWith))
        if (canChange) MenuLine(R.drawable.ic_copy, R.string.copy, then(actions.onCopy))
    }
}

/** What stands above the tools is given by the page. */
@Composable
internal fun ViewFoot(
    canChange: Boolean,
    notice: Notice?,
    actions: ViewActions,
    above: @Composable ColumnScope.() -> Unit,
) = Column(
    Modifier
        .fillMaxWidth()
        .background(Brush.verticalGradient(listOf(Color.Transparent, KindColors.shade)))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        .padding(top = Space.xl, bottom = Space.s),
    Arrangement.spacedBy(Space.s),
    Alignment.CenterHorizontally,
) {
    if (notice is Notice.Failed) {
        Text(textOf(notice), Modifier.padding(horizontal = Space.l), textAlign = TextAlign.Center)
    }
    above()
    Row(Modifier.widthIn(max = Size.contentMax).fillMaxWidth().padding(horizontal = Space.l)) {
        val each = Modifier.weight(1f)
        actions.onSend?.let { Tool(R.drawable.ic_share, R.string.send, each, it) }
        if (canChange) {
            Tool(R.drawable.ic_edit, R.string.rename, each, actions.onRename)
            Tool(R.drawable.ic_move, R.string.move, each, actions.onMove)
            Tool(R.drawable.ic_delete, R.string.delete, each, actions.onDelete)
        } else {
            actions.onOpenWith?.let { Tool(R.drawable.ic_apps, R.string.open_with, each, it) }
        }
    }
}

@Composable
private fun Tool(
    @DrawableRes icon: Int,
    @StringRes name: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier
            .givesWay(touch)
            .clip(RoundedCornerShape(Corner.card))
            .clickable(touch, LocalIndication.current, role = Role.Button, onClick = onClick)
            .heightIn(min = Size.mainButton)
            .padding(vertical = Space.s),
        Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        // With big text no word would fit, so it is only read aloud
        val hasWord = LocalDensity.current.fontScale < BIG_TEXT
        Icon(painterResource(icon), if (hasWord) null else stringResource(name), Modifier.size(Size.icon))
        if (hasWord) Text(stringResource(name), maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
}
