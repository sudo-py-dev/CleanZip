package com.cleanfolder.app.pdf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.desk.Read
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.PageBar
import com.cleanfolder.app.ui.SoftButton
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.theme.Space

@Composable
internal fun PdfBar(
    read: Read,
    page: Int,
    isDark: Boolean,
    actions: PdfActions,
    onSearch: () -> Unit,
) = PageBar(short(read.file.name), actions.onBack) {
    if (read.leaves.hasWords) IconAction(R.drawable.ic_search, stringResource(R.string.search), onClick = onSearch)
    DotsMenu { then ->
        val paper = if (isDark) R.string.light_paper else R.string.dark_paper
        MenuLine(R.drawable.ic_dark, paper, then { actions.onDark(!isDark) })
        if (actions.isSecret) return@DotsMenu
        MenuLine(R.drawable.ic_share, R.string.send, then(actions.onSend))
        actions.onPrint?.let { MenuLine(R.drawable.ic_print, R.string.print, then(it)) }
        MenuLine(R.drawable.ic_apps, R.string.open_with, then(actions.onOpenWith))
        HorizontalDivider()
        MenuLine(R.drawable.ic_image, R.string.save_page, then { actions.onSavePage(page) })
        MenuLine(R.drawable.ic_share, R.string.send_page, then { actions.onSendPage(page) })
    }
}

/** The words that are chosen, or what the app has to say. */
@Composable
internal fun PdfFoot(
    text: String,
    isChoosing: Boolean,
    notice: Notice?,
    onCopy: (String) -> Unit,
    onLeave: () -> Unit,
) = Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = Space.xs) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
        if (notice != null) Column(Modifier.padding(Space.l, Space.m)) { NoticeLine(notice) }
        if (!isChoosing) return@Column
        Row(
            Modifier.padding(start = Space.xs, end = Space.l).padding(vertical = Space.xs),
            Arrangement.spacedBy(Space.s),
            Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_close, stringResource(R.string.cancel), onClick = onLeave)
            Text(
                text.trim(),
                Modifier.weight(1f),
                overflow = TextOverflow.MiddleEllipsis,
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
            )
            SoftButton(stringResource(R.string.copy), { onCopy(text) })
        }
    }
}
