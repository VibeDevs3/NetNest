package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One bar of observed DNS query volume.
 *
 * @property label Short axis label, already localised/formatted by the caller.
 * @property total Queries in the bucket.
 * @property blocked Queries blocked inside the same bucket.
 */
data class NetNestChartBar(
    val label: String,
    val total: Int,
    val blocked: Int
)

/**
 * Flat, zero-elevation bar chart for query volume.
 *
 * Design rules enforced here:
 * - No gradients, no shadows, no elevation: depth comes from tonal surfaces only.
 * - Bars are drawn from supplied data only. The component never interpolates or
 *   invents a bucket, so an empty window renders as an explicit empty state.
 * - Blocked volume is drawn as the bottom slice of the same bar, so the blocked
 *   share is readable without a second axis.
 *
 * @param bars Ordered bars, oldest first. Callers must supply every bucket.
 * @param emptyLabel Shown when [bars] is empty or all-zero and no data exists.
 */
@Composable
fun NetNestTrafficChart(
    bars: List<NetNestChartBar>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    emptyLabel: String? = null,
    chartContentDescription: String? = null
) {
    if (bars.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            if (emptyLabel != null) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    // A single non-zero value sets the scale; an all-zero window still renders
    // flat baseline stubs instead of a blank area, so "no queries" is visible.
    val maxValue = bars.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1

    // The chart is one graphic, not a list of numbers: assistive tech gets the
    // caller's summary sentence (which already contains the real figures) instead
    // of reading 8 unlabelled bars. Bar labels stay as visible text only.
    val chartSemantics = if (chartContentDescription != null) {
        Modifier.clearAndSetSemantics { contentDescription = chartContentDescription }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(chartSemantics),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { bar ->
            val totalFraction = (bar.total.toFloat() / maxValue).coerceIn(0f, 1f)
            val blockedFraction = (bar.blocked.toFloat() / maxValue).coerceIn(0f, 1f)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(totalFraction.coerceAtLeast(MIN_VISIBLE_FRACTION))
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(
                                    if (bar.total > 0) {
                                        (blockedFraction / totalFraction).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                )
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.85f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                    // A 12-hour tick ("12 AM") is wider than a bare hour. Shrink the
                    // tick a step or two on narrow screens rather than clip it.
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 8.sp,
                        maxFontSize = 11.sp
                    )
                )
            }
        }
    }
}

/** Keeps an empty bucket visible as a baseline stub rather than vanishing. */
private const val MIN_VISIBLE_FRACTION = 0.02f

/**
 * Compact legend for [NetNestTrafficChart].
 */
@Composable
fun NetNestTrafficChartLegend(
    totalLabel: String,
    blockedLabel: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendSwatch(
            color = MaterialTheme.colorScheme.primaryContainer,
            label = totalLabel
        )
        LegendSwatch(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
            label = blockedLabel
        )
    }
}

@Composable
private fun LegendSwatch(
    color: androidx.compose.ui.graphics.Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {}
    ) {
        Box(
            modifier = Modifier
                .size(width = 10.dp, height = 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
