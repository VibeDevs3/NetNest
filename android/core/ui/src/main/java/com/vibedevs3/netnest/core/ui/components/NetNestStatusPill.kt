package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors

enum class NetNestStatusLevel {
    ONLINE,
    WARNING,
    OFFLINE,
    NEUTRAL,
    PRIMARY
}

/**
 * Standard status pill badge for displaying protection, device, or network statuses.
 * Follows Material 3 Expressive tokens with >=48dp touch accessibility compliance when clickable,
 * and high-contrast semantic color pairings.
 */
@Composable
fun NetNestStatusPill(
    label: String,
    level: NetNestStatusLevel,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
    accessibilityDescription: String? = null
) {
    val extendedColors = MaterialTheme.netnestExtendedColors

    val (containerColor, contentColor, dotColor) = when (level) {
        NetNestStatusLevel.ONLINE -> Triple(
            extendedColors.statusOnlineContainer,
            extendedColors.onStatusOnlineContainer,
            extendedColors.statusOnline
        )
        NetNestStatusLevel.WARNING -> Triple(
            extendedColors.statusWarningContainer,
            extendedColors.onStatusWarningContainer,
            extendedColors.statusWarning
        )
        NetNestStatusLevel.OFFLINE -> Triple(
            extendedColors.statusOfflineContainer,
            extendedColors.onStatusOfflineContainer,
            extendedColors.statusOffline
        )
        NetNestStatusLevel.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline
        )
        NetNestStatusLevel.PRIMARY -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) {
                if (accessibilityDescription != null) {
                    contentDescription = accessibilityDescription
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}
