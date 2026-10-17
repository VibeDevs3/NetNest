package com.vibedevs3.netnest.core.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * NetNest Material 3 Expressive Shape scale.
 * Enforces generous, parent-friendly corner radii across all surfaces:
 * - Extra Small: 8dp
 * - Small: 12dp (filter chips, tags)
 * - Medium: 16dp (text input containers, action rows)
 * - Large: 20dp (standard list cards, content containers)
 * - Extra Large: 24dp (hero cards, alert dialogs)
 */
val NetNestShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/**
 * Reusable surface shapes adhering to Material 3 Expressive guidelines.
 */
val NetNestHeroShape = RoundedCornerShape(24.dp)
val NetNestCardShape = RoundedCornerShape(20.dp)
val NetNestDialogShape = RoundedCornerShape(24.dp)
val NetNestBottomSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val NetNestPillShape = CircleShape
val NetNestInputShape = RoundedCornerShape(16.dp)
val NetNestChipShape = RoundedCornerShape(12.dp)
