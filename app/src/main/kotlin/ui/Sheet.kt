package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** Comes up from below. A swipe, a touch beside it or Back closes it, unless something in it is at work. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(
    onClose: () -> Unit,
    canClose: Boolean = true,
    /** When it is there the sheet goes down, and then this is done. */
    last: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state =
        rememberBottomSheetState(
            SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    LaunchedEffect(last) {
        if (last == null) return@LaunchedEffect
        state.hide()
        last()
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = state,
        sheetGesturesEnabled = canClose,
        shape = RoundedCornerShape(topStart = Corner.sheet, topEnd = Corner.sheet),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { Box(Modifier.size(Size.touchMin), Alignment.Center) { BottomSheetDefaults.DragHandle() } },
        properties =
            ModalBottomSheetProperties(
                shouldDismissOnBackPress = canClose,
                shouldDismissOnClickOutside = canClose,
            ),
    ) { Column(Modifier.padding(horizontal = Space.xl).padding(bottom = Space.l), content = content) }
}
