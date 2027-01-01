package com.cleanfolder.app

import androidx.compose.runtime.Composable

/** Google Play updates the app, so here is nothing to say. */
@Composable
@Suppress("UNUSED_PARAMETER") // why: the version for GitHub needs it
fun UpdateNotice(onLink: (String) -> Unit) = Unit

@Composable
@Suppress("UNUSED_PARAMETER") // why: the same
fun UpdateSettings(onLink: (String) -> Unit) = Unit
