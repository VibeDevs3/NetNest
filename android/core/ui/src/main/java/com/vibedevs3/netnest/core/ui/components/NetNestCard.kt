package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.theme.NetNestCardShape
import com.vibedevs3.netnest.core.ui.theme.NetNestHeroShape

/**
 * Standard NetNest Card conforming to Material 3 Expressive Flat Surface architecture.
 * Enforces:
 * - 0dp elevation with zero drop shadows.
 * - Generous rounded corners (20dp standard).
 * - Depth achieved purely through surfaceContainer tonal coloring.
 *
 * @param onClick Non-null makes the whole card a single tappable target, which is
 * the accessible pattern for "this card opens a screen". Null keeps it static.
 */
@Composable
fun NetNestCard(
    modifier: Modifier = Modifier,
    shape: Shape = NetNestCardShape,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            content = content
        )
    }
}

/**
 * Hero-level NetNest Card for primary emphasis (e.g. Connected Box Card, Hero Highlights).
 * Uses 24dp rounded corners and surfaceContainer tonal container.
 */
@Composable
fun NetNestHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = NetNestHeroShape,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            draggedElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        border = border,
        content = content
    )
}
