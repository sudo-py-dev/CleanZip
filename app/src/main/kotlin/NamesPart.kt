package com.cleanzip.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.engine.Numbering
import com.cleanzip.app.engine.newNames
import com.cleanzip.app.names.NamesScreen
import com.cleanzip.app.names.Naming
import com.cleanzip.app.names.NamingActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Finds out the new names while the person types. */
@Composable
internal fun NamesPart(
    desk: Desk,
    files: Set<File>,
    onBack: () -> Unit,
) {
    var bare by rememberSaveable { mutableStateOf("") } // why: Compose keeps it over a turn
    var numbering by rememberSaveable { mutableStateOf(Numbering.PLAIN) } // why: Compose keeps it over a turn
    val old = remember(files) { newNames(files.toList(), "", numbering) }
    val names by produceState(old, files, bare, numbering) {
        value = withContext(Dispatchers.IO) { newNames(files.toList(), bare, numbering) }
    }
    SideEffect { Place.screen = "names" }
    BackHandler(onBack = onBack)
    val actions =
        NamingActions(
            onType = { bare = it },
            onNumbering = { numbering = it },
            onRename = {
                desk.picking.renameAll(files.toList(), bare, numbering)
                onBack()
            },
            onBack = onBack,
        )
    NamesScreen(Naming(bare, numbering, names), actions)
}
