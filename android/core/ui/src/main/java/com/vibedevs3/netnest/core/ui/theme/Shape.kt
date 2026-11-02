package com.vibedevs3.netnest.core.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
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

data class GroupedCornerRadii(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomStart: Dp,
    val bottomEnd: Dp
)

/**
 * Calculates the corner radii for an item in a grouped list.
 *
 * @param index The current index of the item.
 * @param totalCount The total number of items in the list.
 * @param largeCorner The corner radius for the outer edges (default 24.dp).
 * @param smallCorner The corner radius for the inner connecting edges (default 6.dp).
 */
fun getGroupedCornerRadii(
    index: Int,
    totalCount: Int,
    largeCorner: Dp = 24.dp,
    smallCorner: Dp = 6.dp
): GroupedCornerRadii {
    return GroupedCornerRadii(
        topStart = if (totalCount <= 1 || index == 0) largeCorner else smallCorner,
        topEnd = if (totalCount <= 1 || index == 0) largeCorner else smallCorner,
        bottomStart = if (totalCount <= 1 || index == totalCount - 1) largeCorner else smallCorner,
        bottomEnd = if (totalCount <= 1 || index == totalCount - 1) largeCorner else smallCorner
    )
}

/**
 * Creates a [RoundedCornerShape] suited for a list item in a grouped list.
 * The first item gets rounded top corners, the last item gets rounded bottom corners,
 * and middle items get sharp corners. If there's only one item, all corners are rounded.
 *
 * @param index The current index of the item.
 * @param totalCount The total number of items in the list.
 * @param largeCorner The corner radius for the outer edges (default 24.dp).
 * @param smallCorner The corner radius for the inner connecting edges (default 6.dp).
 */
fun groupedCornerShape(
    index: Int,
    totalCount: Int,
    largeCorner: Dp = 24.dp,
    smallCorner: Dp = 6.dp
): RoundedCornerShape {
    val radii = getGroupedCornerRadii(index, totalCount, largeCorner, smallCorner)
    return RoundedCornerShape(
        topStart = radii.topStart,
        topEnd = radii.topEnd,
        bottomStart = radii.bottomStart,
        bottomEnd = radii.bottomEnd
    )
}

