package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.simpleVerticalScrollbar
import com.vibedevs3.netnest.feature.profiles.R

/**
 * Model representing a quick-pick preset domain suggestion with an authentic brand vector logo.
 */
private data class PresetDomain(
    val name: String,
    val domain: String,
    val iconResId: Int,
    val brandTint: Color
)

/**
 * Add Domain Rule bottom sheet applying the signature DIU Campus Schedule bottom sheet design pattern:
 * - Floating modal card with 40dp rounded corners
 * - Atmospheric top vertical gradient header with 40dp rounded icon badge and primary/accent dismiss action
 * - Structured SectionBlocks with clear hierarchy
 * - Action cards with subtle border stroke, tonal background, and icon badge
 * - Tonal input fields with surfaceContainerLow containers and custom borders
 * - Carousel with authentic vector logos in branded circular containers
 * - Info preview banner with subtle tint and border
 * - 54dp pill primary action CTA with elevation and loading states
 * - Smooth vertical scrollbar
 */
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

    // Popular presets excluding the 10 services managed in ChildProfileScreen
    val popularPresets = remember(isBlock) {
        if (isBlock) {
            listOf(
                PresetDomain("Reddit", "reddit.com", R.drawable.ic_logo_reddit, Color(0xFFFF4500)),
                PresetDomain("Twitch", "twitch.tv", R.drawable.ic_logo_twitch, Color(0xFF9146FF)),
                PresetDomain("Netflix", "netflix.com", R.drawable.ic_logo_netflix, Color(0xFFE50914)),
                PresetDomain("Snapchat", "snapchat.com", R.drawable.ic_logo_snapchat, Color(0xFFFFFC00)),
                PresetDomain("X", "x.com", R.drawable.ic_logo_x, Color(0xFF71767B)),
                PresetDomain("Pinterest", "pinterest.com", R.drawable.ic_logo_pinterest, Color(0xFFBD081C)),
                PresetDomain("Spotify", "spotify.com", R.drawable.ic_logo_spotify, Color(0xFF1DB954)),
                PresetDomain("Steam", "steampowered.com", R.drawable.ic_logo_steam, Color(0xFF66C0F4)),
                PresetDomain("Epic Games", "epicgames.com", R.drawable.ic_logo_epicgames, Color(0xFF313131)),
                PresetDomain("ChatGPT", "chatgpt.com", R.drawable.ic_logo_chatgpt, Color(0xFF10A37F)),
                PresetDomain("Kick", "kick.com", R.drawable.ic_logo_kick, Color(0xFF53FC18)),
                PresetDomain("9GAG", "9gag.com", R.drawable.ic_logo_9gag, Color(0xFF000000))
            )
        } else {
            listOf(
                PresetDomain("Khan Academy", "khanacademy.org", R.drawable.ic_logo_khan_academy, Color(0xFF14BF96)),
                PresetDomain("Wikipedia", "wikipedia.org", R.drawable.ic_logo_wikipedia, Color(0xFF54595D)),
                PresetDomain("Duolingo", "duolingo.com", R.drawable.ic_logo_duolingo, Color(0xFF58CC02)),
                PresetDomain("PBS Kids", "pbskids.org", R.drawable.ic_logo_pbs_kids, Color(0xFF389B00)),
                PresetDomain("Scratch", "scratch.mit.edu", R.drawable.ic_logo_scratch, Color(0xFFFFAB19)),
                PresetDomain("Code.org", "code.org", R.drawable.ic_logo_code_org, Color(0xFF0094C6)),
                PresetDomain("Classroom", "classroom.google.com", R.drawable.ic_logo_classroom, Color(0xFF2BA24C)),
                PresetDomain("Coolmath", "coolmathgames.com", R.drawable.ic_logo_coolmath, Color(0xFF3369E8)),
                PresetDomain("BrainPOP", "brainpop.com", R.drawable.ic_logo_brainpop, Color(0xFFFF7B00)),
                PresetDomain("Quizlet", "quizlet.com", R.drawable.ic_logo_quizlet, Color(0xFF4257B2))
            )
        }
    }

    val isDark = isSystemInDarkTheme()
    val emeraldGreen = if (isDark) Color(0xFF388E3C) else Color(0xFF2E7D32)

    val currentAccent by animateColorAsState(
        targetValue = if (isBlock) MaterialTheme.colorScheme.error else emeraldGreen,
        label = "currentAccent"
    )

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        val scrollState = rememberScrollState()

        Column(modifier = Modifier.fillMaxWidth()) {
            // ── 1. Top Header with Atmospheric Gradient & Badge (DIU Pattern) ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                currentAccent.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(currentAccent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isBlock) R.drawable.ic_block else R.drawable.ic_shield_check
                                ),
                                contentDescription = null,
                                tint = currentAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.child_profile_sheet_add_rule_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    lineHeight = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.child_profile_sheet_add_rule_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.child_profile_sheet_dismiss),
                            tint = currentAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // ── Scrollable Body ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .simpleVerticalScrollbar(
                        state = scrollState,
                        color = currentAccent.copy(alpha = 0.45f)
                    )
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ── 2. Section: Rule Action (DIU Option Cards) ──
                SectionBlock(
                    title = stringResource(R.string.child_profile_sheet_section_rule_type)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Block Site Card
                        val isBlockSelected = isBlock
                        val blockBorderColor by animateColorAsState(
                            targetValue = if (isBlockSelected) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                            label = "blockBorder"
                        )
                        val blockBgColor by animateColorAsState(
                            targetValue = if (isBlockSelected) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            label = "blockBg"
                        )

                        Surface(
                            onClick = { isBlock = true },
                            shape = RoundedCornerShape(18.dp),
                            color = blockBgColor,
                            border = BorderStroke(1.dp, blockBorderColor),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isBlockSelected) {
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_block),
                                        contentDescription = null,
                                        tint = if (isBlockSelected) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_sheet_block_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    color = if (isBlockSelected) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_sheet_block_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Always Allow Card
                        val isAllowSelected = !isBlock
                        val allowBorderColor by animateColorAsState(
                            targetValue = if (isAllowSelected) {
                                emeraldGreen.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                            label = "allowBorder"
                        )
                        val allowBgColor by animateColorAsState(
                            targetValue = if (isAllowSelected) {
                                emeraldGreen.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            label = "allowBg"
                        )

                        Surface(
                            onClick = { isBlock = false },
                            shape = RoundedCornerShape(18.dp),
                            color = allowBgColor,
                            border = BorderStroke(1.dp, allowBorderColor),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isAllowSelected) {
                                                emeraldGreen.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isAllowSelected) {
                                            emeraldGreen
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_sheet_allow_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    color = if (isAllowSelected) {
                                        emeraldGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_sheet_allow_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // ── 3. Section: Target Domain (DIU Styled Input) ──
                SectionBlock(
                    title = stringResource(R.string.child_profile_sheet_section_domain)
                ) {
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text(stringResource(R.string.child_profile_sheet_domain_label)) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.child_profile_domain_placeholder),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_globe),
                                contentDescription = null,
                                tint = currentAccent,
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
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = currentAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedLabelColor = currentAccent
                        ),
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
                }

                // ── 4. Section: Frequently Blocked / Recommended Presets (DIU Carousel) ──
                SectionBlock(
                    title = if (isBlock) {
                        stringResource(R.string.child_profile_sheet_popular_block_suggestions)
                    } else {
                        stringResource(R.string.child_profile_sheet_popular_allow_suggestions)
                    },
                    trailing = {
                        Text(
                            text = stringResource(R.string.child_profile_sheet_tap_to_autofill),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(popularPresets, key = { it.domain }) { preset ->
                            val isSelectedPreset = cleanDomain == preset.domain
                            val itemBorderColor by animateColorAsState(
                                targetValue = if (isSelectedPreset) {
                                    currentAccent.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                                label = "presetBorder_${preset.domain}"
                            )
                            val itemContainerColor by animateColorAsState(
                                targetValue = if (isSelectedPreset) {
                                    currentAccent.copy(alpha = 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                label = "presetBg_${preset.domain}"
                            )
                            val itemTextColor by animateColorAsState(
                                targetValue = if (isSelectedPreset) {
                                    currentAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                label = "presetText_${preset.domain}"
                            )

                            Surface(
                                onClick = { domainInput = preset.domain },
                                shape = RoundedCornerShape(16.dp),
                                color = itemContainerColor,
                                border = BorderStroke(1.dp, itemBorderColor),
                                modifier = Modifier.animateContentSize()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelectedPreset) {
                                                    currentAccent.copy(alpha = 0.16f)
                                                } else {
                                                    preset.brandTint.copy(alpha = 0.14f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = preset.iconResId),
                                            contentDescription = preset.name,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = itemTextColor
                                        )
                                        Text(
                                            text = preset.domain,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = if (isSelectedPreset) {
                                                currentAccent.copy(alpha = 0.8f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── 5. Live Protection Preview Banner (DIU Info Banner Pattern) ──
                AnimatedVisibility(
                    visible = cleanDomain.isNotBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = currentAccent.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, currentAccent.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(currentAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = if (isBlock) R.drawable.ic_shield else R.drawable.ic_shield_check
                                    ),
                                    contentDescription = null,
                                    tint = currentAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isBlock) {
                                    stringResource(R.string.child_profile_sheet_preview_blocking, cleanDomain)
                                } else {
                                    stringResource(R.string.child_profile_sheet_preview_allowing, cleanDomain)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // ── 6. Primary Action CTA Button (DIU Button Pattern) ──
                Button(
                    onClick = { onConfirm(cleanDomain, isBlock) },
                    enabled = cleanDomain.isNotBlank() && !isSubmitting,
                    shape = RoundedCornerShape(27.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentAccent,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 0.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isBlock) R.drawable.ic_block else R.drawable.ic_shield_check
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isBlock) {
                                    stringResource(R.string.child_profile_sheet_cta_block)
                                } else {
                                    stringResource(R.string.child_profile_sheet_cta_allow)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable section block component modeled after DIU Campus Schedule's SectionBlock.
 */
@Composable
private fun SectionBlock(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = 0.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            trailing?.invoke()
        }
        content()
    }
}
