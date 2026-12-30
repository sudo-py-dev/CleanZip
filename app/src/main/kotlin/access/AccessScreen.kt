package com.cleanzip.app.access

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.R
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.Logo
import com.cleanzip.app.ui.MainButton
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.theme.Size

/** The first thing a new person sees. It says why, before Android asks. */
@Composable
fun AccessScreen(
    hasNoPage: Boolean,
    onAllow: () -> Unit,
) = Page(
    stringResource(R.string.app_name),
    bottom = {
        if (hasNoPage) Text(stringResource(R.string.access_no_page), color = MaterialTheme.colorScheme.error)
        MainButton(R.drawable.ic_folder, stringResource(R.string.allow_access), onAllow)
    },
) { modifier ->
    Centered(modifier) {
        Logo(Size.logo)
        Text(
            stringResource(R.string.access_title),
            Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            stringResource(R.string.access_about),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
