package com.vibedevs3.netnest.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Reusable, card-free empty state component adhering strictly to NetNest design rules:
 * 1. An image/illustration OR an icon near the top (actual image asset or vector icon, not boxed in a circle).
 * 2. A concise, clear title.
 * 3. A short explanatory subtitle.
 * 4. An optional next action (e.g. outlined button or unboxed icon action).
 *
 * NOTE: Never wrap this component inside a Card or decorative container.
 */
@Composable
fun NetNestEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationResId: Int? = null,
    @DrawableRes iconResId: Int? = null,
    illustrationContentDescription: String? = null,
    illustrationModifier: Modifier = Modifier
        .size(240.dp)
        .padding(bottom = 20.dp),
    iconModifier: Modifier = Modifier
        .size(200.dp)
        .padding(bottom = 20.dp),
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (illustrationResId != null) {
            Image(
                painter = painterResource(id = illustrationResId),
                contentDescription = illustrationContentDescription,
                modifier = illustrationModifier,
                contentScale = ContentScale.Fit
            )
        } else if (iconResId != null) {
            Icon(
                painter = painterResource(id = iconResId),
                contentDescription = illustrationContentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = iconModifier,
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        if (action != null) {
            Spacer(modifier = Modifier.height(24.dp))
            action()
        }
    }
}