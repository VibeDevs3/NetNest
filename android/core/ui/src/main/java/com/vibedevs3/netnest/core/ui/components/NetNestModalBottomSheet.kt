package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val NetNestBottomSheetDefaultPadding = 8.dp
val NetNestBottomSheetCornerRadius = 40.dp
val NetNestBottomSheetDragHandleWidth = 40.dp
val NetNestBottomSheetDragHandleHeight = 4.dp
val NetNestBottomSheetDragHandleVerticalPadding = 12.dp
val NetNestBottomSheetDragHandleCornerRadius = 2.dp

/**
 * Universal drag handle component adhering to NetNest floating bottom sheet specs.
 */
@Composable
fun NetNestBottomSheetDragHandle(
    modifier: Modifier = Modifier,
    color: Color = Color.Gray.copy(alpha = 0.3f)
) {
    Box(
        modifier = modifier
            .padding(vertical = NetNestBottomSheetDragHandleVerticalPadding)
            .width(NetNestBottomSheetDragHandleWidth)
            .height(NetNestBottomSheetDragHandleHeight)
            .background(
                color = color,
                shape = RoundedCornerShape(NetNestBottomSheetDragHandleCornerRadius)
            )
    )
}

/**
 * Universal NetNest Modal Bottom Sheet design with floating card styling,
 * 40.dp rounded corners, system bar insets, and a clean pill drag handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetNestModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("DEPRECATION")
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape: Shape = RoundedCornerShape(NetNestBottomSheetCornerRadius),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { NetNestBottomSheetDragHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .padding(NetNestBottomSheetDefaultPadding)
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(modifier),
        sheetState = sheetState,
        shape = shape,
        dragHandle = dragHandle,
        containerColor = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        content = content
    )
}
