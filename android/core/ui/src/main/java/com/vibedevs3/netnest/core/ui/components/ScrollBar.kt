package com.vibedevs3.netnest.core.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight vertical scrollbar drawing directly onto scrollable containers.
 * Inspired by DIU Campus Schedule scrollbar pattern.
 */
@SuppressLint("UnnecessaryComposedModifier")
@Composable
fun Modifier.simpleVerticalScrollbar(
    state: ScrollState,
    height: Dp = 160.dp,
    width: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
): Modifier = composed {
    drawWithContent {
        drawContent()

        if (state.maxValue > 0) {
            val visibleHeight = size.height
            val scrollbarHeight = height.toPx().coerceAtMost(visibleHeight * 0.4f)

            val scrollbarOffsetY = state.value * (visibleHeight - scrollbarHeight) / state.maxValue

            drawRoundRect(
                color = color,
                topLeft = Offset(this.size.width - width.toPx() - 2.dp.toPx(), scrollbarOffsetY),
                size = Size(width.toPx(), scrollbarHeight),
                cornerRadius = CornerRadius(width.toPx() / 2, width.toPx() / 2)
            )
        }
    }
}
