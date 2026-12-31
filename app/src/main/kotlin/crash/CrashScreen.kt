package com.cleanzip.app.crash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import com.cleanzip.app.R
import com.cleanzip.app.ui.AppCard
import com.cleanzip.app.ui.Beside
import com.cleanzip.app.ui.MainButton
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.SideButton
import com.cleanzip.app.ui.rememberFeel
import com.cleanzip.app.ui.theme.Space

/** Says what happened, and shows the whole report before anybody gets it. */
@Composable
fun CrashScreen(
    report: String,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onReport: () -> Boolean,
) = Page(
    stringResource(R.string.crash_title),
    bottom = {
        Answers(onCopy, onReport) { MainButton(R.drawable.ic_refresh, stringResource(R.string.open_again), onOpen) }
    },
) { modifier -> Report(report, stringResource(R.string.crash_about), modifier) }

/** The same report later, from About. */
@Composable
fun CrashesScreen(
    crashes: Crashes,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var report by remember { mutableStateOf(crashes.last) } // why: Delete takes it off the screen too
    val shown = report
    Page(
        stringResource(R.string.crash_reports),
        onBack = onBack,
        bottom =
            shown?.let {
                {
                    Answers({ context.copyReport(it) }, { context.openForm(it) }) {
                        QuietButton(
                            stringResource(R.string.delete),
                            {
                                crashes.forget()
                                report = null
                            },
                            icon = R.drawable.ic_delete,
                        )
                    }
                }
            },
    ) { modifier ->
        if (shown == null) {
            Message(R.drawable.ic_check, stringResource(R.string.no_crash), modifier)
        } else {
            Report(shown, stringResource(R.string.crash_later), modifier)
        }
    }
}

@Composable
private fun Answers(
    onCopy: () -> Unit,
    onReport: () -> Boolean,
    first: @Composable () -> Unit,
) {
    var isCopied by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    var hasNoBrowser by rememberSaveable { mutableStateOf(false) } // why: the same
    val feel = rememberFeel()
    if (hasNoBrowser) {
        Text(
            stringResource(R.string.crash_no_browser),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error,
        )
    }
    first()
    Beside(
        {
            val icon = if (isCopied) R.drawable.ic_check else R.drawable.ic_copy
            val text = stringResource(if (isCopied) R.string.copied else R.string.copy)
            SideButton(icon, text, {
                onCopy()
                feel.ended(isGood = true)
                isCopied = true
            }, it)
        },
        {
            val text = stringResource(R.string.report_on_github)
            SideButton(R.drawable.ic_github, text, { hasNoBrowser = !onReport() }, it)
        },
    )
}

@Composable
private fun Report(
    report: String,
    about: String,
    modifier: Modifier,
) = Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
    Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant)
    AppCard {
        Text(stringResource(R.string.crash_report), style = MaterialTheme.typography.titleMedium)
        SelectionContainer {
            val style = MaterialTheme.typography.bodySmall
            Text(report, style = style.copy(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr))
        }
    }
}
