package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.simpleVerticalScrollbar
import com.vibedevs3.netnest.feature.profiles.R

/**
 * Domain preset model for quick fill suggestions.
 */
private data class PresetDomain(
    val name: String,
    val domain: String,
    val iconResId: Int
)

/**
 * Completely redesigned Add Domain Rule bottom sheet:
 * - Clear, prominent instructional section headers ("Select a rule", "Enter target domain", "Or pick a popular website")
 * - Zero borders on cards, buttons, and chips (borderless M3 Expressive design)
 * - Zero gradients and zero decorative badge icons
 * - 100% theme-driven colors using MaterialTheme.colorScheme (no hardcoded color literals)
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
    val blockPresets = remember {
        listOf(
            PresetDomain("Reddit", "reddit.com", R.drawable.ic_logo_reddit),
            PresetDomain("Twitch", "twitch.tv", R.drawable.ic_logo_twitch),
            PresetDomain("Netflix", "netflix.com", R.drawable.ic_logo_netflix),
            PresetDomain("Snapchat", "snapchat.com", R.drawable.ic_logo_snapchat),
            PresetDomain("X", "x.com", R.drawable.ic_logo_x),
            PresetDomain("Pinterest", "pinterest.com", R.drawable.ic_logo_pinterest),
            PresetDomain("Spotify", "spotify.com", R.drawable.ic_logo_spotify),
            PresetDomain("Steam", "steampowered.com", R.drawable.ic_logo_steam),
            PresetDomain("Epic Games", "epicgames.com", R.drawable.ic_logo_epicgames),
            PresetDomain("ChatGPT", "chatgpt.com", R.drawable.ic_logo_chatgpt),
            PresetDomain("Kick", "kick.com", R.drawable.ic_logo_kick),
            PresetDomain("9GAG", "9gag.com", R.drawable.ic_logo_9gag)
        )
    }

    val allowPresets = remember {
        listOf(
            PresetDomain("Khan Academy", "khanacademy.org", R.drawable.ic_logo_khan_academy),
            PresetDomain("Wikipedia", "wikipedia.org", R.drawable.ic_logo_wikipedia),
            PresetDomain("Duolingo", "duolingo.com", R.drawable.ic_logo_duolingo),
            PresetDomain("PBS Kids", "pbskids.org", R.drawable.ic_logo_pbs_kids),
            PresetDomain("Scratch", "scratch.mit.edu", R.drawable.ic_logo_scratch),
            PresetDomain("Code.org", "code.org", R.drawable.ic_logo_code_org),
            PresetDomain("Classroom", "classroom.google.com", R.drawable.ic_logo_classroom),
            PresetDomain("Coolmath", "coolmathgames.com", R.drawable.ic_logo_coolmath),
            PresetDomain("BrainPOP", "brainpop.com", R.drawable.ic_logo_brainpop),
            PresetDomain("Quizlet", "quizlet.com", R.drawable.ic_logo_quizlet)
        )
    }

    val currentPresets = if (isBlock) blockPresets else allowPresets

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            // ── Clean Header (Title + Subtitle + Close Button, No Gradient, No Icon) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_rule_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_rule_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.child_profile_sheet_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // ── Scrollable Form Body ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .simpleVerticalScrollbar(
                        state = scrollState,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // ── 1. Select a rule (Bigger Section Header & Borderless Selection Cards) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_rule_type)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Block Card (No Border)
                        val blockSelected = isBlock
                        val blockBg by animateColorAsState(
                            targetValue = if (blockSelected) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "blockCardBg"
                        )
                        val blockContentColor by animateColorAsState(
                            targetValue = if (blockSelected) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "blockCardText"
                        )

                        Surface(
                            onClick = { isBlock = true },
                            shape = RoundedCornerShape(16.dp),
                            color = blockBg,
                            border = null,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_block),
                                    contentDescription = null,
                                    tint = blockContentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.child_profile_sheet_block_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (blockSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 15.sp
                                        ),
                                        color = blockContentColor
                                    )
                                    Text(
                                        text = stringResource(R.string.child_profile_sheet_block_desc),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = blockContentColor.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // Always Allow Card (No Border)
                        val allowSelected = !isBlock
                        val allowBg by animateColorAsState(
                            targetValue = if (allowSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "allowCardBg"
                        )
                        val allowContentColor by animateColorAsState(
                            targetValue = if (allowSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "allowCardText"
                        )

                        Surface(
                            onClick = { isBlock = false },
                            shape = RoundedCornerShape(16.dp),
                            color = allowBg,
                            border = null,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = allowContentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.child_profile_sheet_allow_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (allowSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 15.sp
                                        ),
                                        color = allowContentColor
                                    )
                                    Text(
                                        text = stringResource(R.string.child_profile_sheet_allow_desc),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = allowContentColor.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 2. Enter target domain (Bigger Section Header & Clear Input) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_domain)
                    )

                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text(stringResource(R.string.child_profile_sheet_domain_label)) },
                        placeholder = {
                            Text(
                                text = if (isBlock) "e.g. reddit.com or netflix.com" else "e.g. wikipedia.org",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_globe),
                                contentDescription = null,
                                tint = if (isBlock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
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
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = if (isBlock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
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

                // ── 3. Or pick a popular website (Bigger Section Header & Borderless Chips) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_presets)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(currentPresets, key = { it.domain }) { preset ->
                            val isSelected = cleanDomain == preset.domain

                            FilterChip(
                                selected = isSelected,
                                onClick = { domainInput = preset.domain },
                                label = {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(id = preset.iconResId),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = if (isBlock) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    selectedLabelColor = if (isBlock) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            )
                        }
                    }
                }

                // ── 4. Primary CTA Button (Borderless Pill) ──
                val buttonColor = if (isBlock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                val buttonTextColor = if (isBlock) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary

                Button(
                    onClick = { onConfirm(cleanDomain, isBlock) },
                    enabled = cleanDomain.isNotBlank() && !isSubmitting,
                    shape = RoundedCornerShape(26.dp),
                    border = null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonColor,
                        contentColor = buttonTextColor,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = buttonTextColor,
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
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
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
 * Big, clear section header without subtitles.
 */
@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    )
}
