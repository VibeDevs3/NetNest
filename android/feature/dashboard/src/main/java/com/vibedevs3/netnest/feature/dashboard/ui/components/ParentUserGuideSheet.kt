package com.vibedevs3.netnest.feature.dashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * Parent-friendly, categorized User Guide Bottom Sheet [S-08] / [HP-06].
 * Replaces the monolithic raw text dialog with structured, digestible cards explaining
 * the 3 protection layers, shields, bedtime routines, router DNS, and offline troubleshooting.
 * Built with flat Material 3 Expressive surfaces (0dp elevation, 28dp top corners, >=48dp touch targets).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentUserGuideSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_menu_book),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = stringResource(R.string.user_guide_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.user_guide_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Card 1: The 3 Protection Layers
            GuideTopicCard(
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                title = stringResource(R.string.user_guide_layers_title),
                description = stringResource(R.string.user_guide_layers_desc),
                shape = groupedCornerShape(index = 0, totalCount = 5)
            )

            // Card 2: Safety Shields & Categories
            GuideTopicCard(
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                title = stringResource(R.string.user_guide_shields_title),
                description = stringResource(R.string.user_guide_shields_desc),
                shape = groupedCornerShape(index = 1, totalCount = 5)
            )

            // Card 3: Bedtime Routines & Quick Pause
            GuideTopicCard(
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                title = stringResource(R.string.user_guide_bedtime_title),
                description = stringResource(R.string.user_guide_bedtime_desc),
                shape = groupedCornerShape(index = 2, totalCount = 5)
            )

            // Card 4: Router DNS & Bypass Prevention
            GuideTopicCard(
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_dns),
                title = stringResource(R.string.user_guide_router_title),
                description = stringResource(R.string.user_guide_router_desc),
                shape = groupedCornerShape(index = 3, totalCount = 5)
            )

            // Card 5: Appliance & Connection Help
            GuideTopicCard(
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_health),
                title = stringResource(R.string.user_guide_troubleshooting_title),
                description = stringResource(R.string.user_guide_troubleshooting_desc),
                shape = groupedCornerShape(index = 4, totalCount = 5)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Dismiss Button (>= 48dp target)
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = stringResource(R.string.user_guide_dismiss_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GuideTopicCard(
    icon: Painter,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = com.vibedevs3.netnest.core.ui.theme.NetNestCardShape
) {
    NetNestCard(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
            )
        }
    }
}
