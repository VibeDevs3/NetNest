package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.feature.profiles.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDomainRuleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (domain: String, isBlock: Boolean) -> Unit,
    isSubmitting: Boolean
) {
    var domainInput by remember { mutableStateOf("") }
    var isBlock by remember { mutableStateOf(true) }

    val cleanDomain = remember(domainInput) {
        domainInput.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .trim()
    }

    // Researched popular internet presets for parental controls
    val popularPresets = remember(isBlock) {
        if (isBlock) {
            listOf(
                "youtube.com",
                "tiktok.com",
                "roblox.com",
                "discord.com",
                "instagram.com",
                "snapchat.com",
                "reddit.com",
                "twitch.tv",
                "netflix.com",
                "facebook.com",
                "x.com",
                "pinterest.com"
            )
        } else {
            listOf(
                "khanacademy.org",
                "wikipedia.org",
                "pbskids.org",
                "duolingo.com",
                "scratch.mit.edu",
                "code.org",
                "google.com",
                "classroom.google.com",
                "coolmathgames.com",
                "brainpop.com"
            )
        }
    }

    val isDark = isSystemInDarkTheme()
    val emeraldGreen = if (isDark) Color(0xFF388E3C) else Color(0xFF2E7D32)
    val emeraldContainer = if (isDark) Color(0xFF1B3D2B) else Color(0xFFD4EED8)

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Artwork Card (Cropped per user specification)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0C101A)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_domain_rule_hero),
                        contentDescription = stringResource(R.string.child_profile_sheet_add_rule_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 2. Header Text
            Column {
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_rule_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_rule_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Action Decision Cards (Block vs Allow - Filled Solid Color when selected, borderless)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Block Action Card (Solid filled error color when selected)
                val blockContainerColor by animateColorAsState(
                    targetValue = if (isBlock) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    label = "blockCardContainer"
                )
                val blockContentColor by animateColorAsState(
                    targetValue = if (isBlock) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    label = "blockCardContent"
                )

                Surface(
                    onClick = { isBlock = true },
                    shape = RoundedCornerShape(24.dp),
                    color = blockContainerColor,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isBlock) MaterialTheme.colorScheme.onError.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_block),
                                contentDescription = null,
                                tint = if (isBlock) MaterialTheme.colorScheme.onError
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_block_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = blockContentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_block_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isBlock) MaterialTheme.colorScheme.onError.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Allow Action Card (Solid filled emerald green when selected)
                val allowContainerColor by animateColorAsState(
                    targetValue = if (!isBlock) {
                        emeraldGreen
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    label = "allowCardContainer"
                )
                val allowContentColor by animateColorAsState(
                    targetValue = if (!isBlock) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    label = "allowCardContent"
                )

                Surface(
                    onClick = { isBlock = false },
                    shape = RoundedCornerShape(24.dp),
                    color = allowContainerColor,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (!isBlock) Color.White.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (!isBlock) Color.White
                                else emeraldGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_allow_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = allowContentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_allow_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!isBlock) Color.White.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Domain URL Input Field
            OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                label = { Text(stringResource(R.string.child_profile_sheet_domain_label)) },
                placeholder = { Text(stringResource(R.string.child_profile_domain_placeholder)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_globe),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (domainInput.isNotBlank()) {
                        IconButton(onClick = { domainInput = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.child_profile_sheet_clear_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (cleanDomain.isNotBlank() && !isSubmitting) {
                            onConfirm(cleanDomain, isBlock)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 5. Popular Presets Chips (Dynamic mode-specific suggestions, borderless)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBlock) {
                        stringResource(R.string.child_profile_sheet_popular_block_suggestions)
                    } else {
                        stringResource(R.string.child_profile_sheet_popular_allow_suggestions)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    popularPresets.forEach { preset ->
                        val isSelectedPreset = cleanDomain == preset
                        FilterChip(
                            selected = isSelectedPreset,
                            onClick = { domainInput = preset },
                            label = { Text(preset) },
                            shape = RoundedCornerShape(20.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = if (isBlock) MaterialTheme.colorScheme.errorContainer else emeraldContainer,
                                selectedLabelColor = if (isBlock) MaterialTheme.colorScheme.onErrorContainer
                                else if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
                            )
                        )
                    }
                }
            }

            // 6. Live Sanitized Preview (Borderless)
            AnimatedVisibility(
                visible = cleanDomain.isNotBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isBlock) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.55f else 0.8f)
                    } else {
                        emeraldContainer.copy(alpha = if (isDark) 0.55f else 0.85f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isBlock) R.drawable.ic_shield
                                else R.drawable.ic_shield_check
                            ),
                            contentDescription = null,
                            tint = if (isBlock) MaterialTheme.colorScheme.error else emeraldGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isBlock) {
                                stringResource(R.string.child_profile_sheet_preview_blocking, cleanDomain)
                            } else {
                                stringResource(R.string.child_profile_sheet_preview_allowing, cleanDomain)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isBlock) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
                            }
                        )
                    }
                }
            }

            // 7. Confirm Button
            Button(
                onClick = { onConfirm(cleanDomain, isBlock) },
                enabled = cleanDomain.isNotBlank() && !isSubmitting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBlock) MaterialTheme.colorScheme.error else emeraldGreen,
                    contentColor = if (isBlock) MaterialTheme.colorScheme.onError else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = if (isBlock) R.drawable.ic_block else R.drawable.ic_shield_check),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBlock) {
                                stringResource(R.string.child_profile_sheet_cta_block)
                            } else {
                                stringResource(R.string.child_profile_sheet_cta_allow)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}