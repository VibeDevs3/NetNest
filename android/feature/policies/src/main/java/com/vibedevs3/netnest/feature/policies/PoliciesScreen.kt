package com.vibedevs3.netnest.feature.policies

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.HelpBulletPoint
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestHelpSheet
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoliciesScreen(
    onNavigateToConnectBox: () -> Unit,
    viewModel: PoliciesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showHelpSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            when (event) {
                is PoliciesEvent.NavigateToConnectBox -> onNavigateToConnectBox()
                is PoliciesEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            NetNestTopAppBar(
                title = stringResource(R.string.policies_title),
                actions = {
                    IconButton(
                        onClick = { showHelpSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("policies_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.policies_help_action_desc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.isBoxConnected) {
                        IconButton(
                            onClick = { viewModel.refreshPolicies(isPullToRefresh = false) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("policies_sync_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.policies_sync_refresh)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when {
            !uiState.isBoxConnected -> {
                NetNestEmptyState(
                    illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_devices,
                    title = stringResource(R.string.policies_empty_unconnected_title),
                    subtitle = stringResource(R.string.policies_empty_unconnected_desc),
                    action = {
                        Button(
                            onClick = onNavigateToConnectBox,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("policies_connect_box_button")
                        ) {
                            Text(
                                text = stringResource(R.string.policies_empty_unconnected_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
            uiState.isLoading && uiState.selectedPolicy == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.refreshPolicies(isPullToRefresh = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Error Banner
                        AnimatedVisibility(
                            visible = uiState.errorMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = uiState.errorMessage?.asString(context) ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Policy Selector (when multiple policies exist)
                        if (uiState.policies.size > 1) {
                            PolicySelectorBar(
                                policies = uiState.policies,
                                selectedPolicy = uiState.selectedPolicy,
                                onSelectPolicy = { viewModel.selectPolicy(it) }
                            )
                        }

                        // Scope & Assignment Card
                        PolicyScopeCard(
                            scope = uiState.policyScope,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Section 1: Safety Shields
                        SafetyShieldsCard(
                            safeSearchEnabled = uiState.selectedPolicy?.safeSearchEnabled ?: true,
                            safeBrowsingEnabled = uiState.selectedPolicy?.safeBrowsingEnabled ?: true,
                            parentalControlEnabled = uiState.selectedPolicy?.parentalControlEnabled ?: true,
                            updatingToggle = uiState.updatingToggle,
                            onToggleSafeSearch = { viewModel.toggleSafeSearch(it) },
                            onToggleSafeBrowsing = { viewModel.toggleSafeBrowsing(it) },
                            onToggleParentalControl = { viewModel.toggleParentalControl(it) }
                        )

                        // Section 2: Content Categories
                        ContentCategoriesCard(
                            isAdultBlocked = uiState.isCategoryBlocked("adult"),
                            isGamblingBlocked = uiState.isCategoryBlocked("gambling"),
                            isSocialBlocked = uiState.isCategoryBlocked("social"),
                            isGamingBlocked = uiState.isCategoryBlocked("gaming"),
                            updatingToggle = uiState.updatingToggle,
                            onToggleCategory = { key, block -> viewModel.toggleCategory(key, block) }
                        )

                        // Section 3: Custom Domain Rules
                        CustomDomainRulesSection(
                            rules = uiState.customRules,
                            allRulesCount = uiState.selectedPolicy?.rules?.filter { !it.type.equals("category", ignoreCase = true) }?.size ?: 0,
                            blockedRulesCount = uiState.selectedPolicy?.rules?.count { !it.type.equals("category", ignoreCase = true) && it.isBlock } ?: 0,
                            allowedRulesCount = uiState.selectedPolicy?.rules?.count { !it.type.equals("category", ignoreCase = true) && it.isAllow } ?: 0,
                            activeFilter = uiState.rulesFilter,
                            onFilterSelected = { viewModel.setRulesFilter(it) },
                            onAddRuleClick = { viewModel.openAddRuleDialog() },
                            onDeleteRuleClick = { viewModel.requestDeleteRule(it) }
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Modern ModalBottomSheet for Adding Rules
    if (uiState.isAddingRule) {
        AddRuleBottomSheet(
            targetInput = uiState.addRuleTargetInput,
            selectedAction = uiState.addRuleAction,
            targetError = uiState.addRuleTargetError?.asString(context),
            isSubmitting = uiState.isSubmittingRule,
            onTargetChange = { viewModel.onAddRuleTargetChange(it) },
            onActionChange = { viewModel.onAddRuleActionChange(it) },
            onDismiss = { viewModel.closeAddRuleDialog() },
            onConfirm = { viewModel.submitAddRule() }
        )
    }

    // Delete Confirmation Dialog
    if (uiState.ruleToDelete != null) {
        val rule = uiState.ruleToDelete!!
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeleteRule() },
            title = {
                Text(
                    text = stringResource(R.string.policies_delete_rule_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.policies_delete_rule_dialog_desc, rule.target),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.executeDeleteRule() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("policies_delete_rule_confirm")
                ) {
                    if (uiState.isDeletingRule) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.policies_delete_rule_dialog_confirm),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissDeleteRule() },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("policies_delete_rule_cancel")
                ) {
                    Text(stringResource(R.string.policies_delete_rule_dialog_cancel))
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    // Contextual Help Sheet for Parents
    if (showHelpSheet) {
        NetNestHelpSheet(
            title = stringResource(R.string.policies_help_title),
            description = stringResource(R.string.policies_help_what_desc),
            bulletPoints = listOf(
                HelpBulletPoint(
                    title = stringResource(R.string.policies_help_shields_title),
                    description = stringResource(R.string.policies_help_shields_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.policies_help_categories_title),
                    description = stringResource(R.string.policies_help_categories_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.policies_help_rules_title),
                    description = stringResource(R.string.policies_help_rules_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.policies_help_inheritance_title),
                    description = stringResource(R.string.policies_help_inheritance_desc)
                )
            ),
            dismissButtonText = stringResource(R.string.policies_help_got_it),
            onDismiss = { showHelpSheet = false }
        )
    }
}

@Composable
private fun PolicySelectorBar(
    policies: List<PolicyUiModel>,
    selectedPolicy: PolicyUiModel?,
    onSelectPolicy: (PolicyUiModel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.policies_selector_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            policies.forEach { policy ->
                val isSelected = selectedPolicy?.id == policy.id
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPolicy(policy) },
                    label = {
                        Text(
                            text = policy.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

@Composable
private fun PolicyScopeCard(
    scope: PolicyScopeUiModel,
    modifier: Modifier = Modifier
) {
    NetNestCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.policies_scope_card_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (scope.isDefaultPolicy) {
                    NetNestStatusPill(
                        label = stringResource(R.string.policies_scope_default_badge),
                        level = NetNestStatusLevel.ONLINE
                    )
                }
            }

            // Protected children row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.policies_scope_assigned_children)}: ",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (scope.assignedProfileNames.isNotEmpty()) {
                        scope.assignedProfileNames.joinToString(", ")
                    } else {
                        stringResource(R.string.policies_scope_no_children)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Device overrides row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.policies_scope_device_overrides)}: ",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (scope.overrideDeviceNames.isNotEmpty()) {
                        scope.overrideDeviceNames.joinToString(", ")
                    } else {
                        stringResource(R.string.policies_scope_no_overrides)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = stringResource(R.string.policies_scope_inheritance_notice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SafetyShieldsCard(
    safeSearchEnabled: Boolean,
    safeBrowsingEnabled: Boolean,
    parentalControlEnabled: Boolean,
    updatingToggle: String?,
    onToggleSafeSearch: (Boolean) -> Unit,
    onToggleSafeBrowsing: (Boolean) -> Unit,
    onToggleParentalControl: (Boolean) -> Unit
) {
    NetNestCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.policies_safety_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // SafeSearch Toggle
            ShieldToggleRow(
                icon = Icons.Default.Search,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onPrimaryContainer,
                title = stringResource(R.string.policies_safesearch_title),
                subtitle = stringResource(R.string.policies_safesearch_desc),
                checked = safeSearchEnabled,
                isLoading = updatingToggle == "safesearch",
                onCheckedChange = onToggleSafeSearch
            )

            // SafeBrowsing Toggle
            ShieldToggleRow(
                icon = Icons.Default.Lock,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onTertiaryContainer,
                title = stringResource(R.string.policies_safebrowsing_title),
                subtitle = stringResource(R.string.policies_safebrowsing_desc),
                checked = safeBrowsingEnabled,
                isLoading = updatingToggle == "safebrowsing",
                onCheckedChange = onToggleSafeBrowsing
            )

            // Parental Controls Toggle
            ShieldToggleRow(
                icon = Icons.Default.Face,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onSecondaryContainer,
                title = stringResource(R.string.policies_parental_title),
                subtitle = stringResource(R.string.policies_parental_desc),
                checked = parentalControlEnabled,
                isLoading = updatingToggle == "parental",
                onCheckedChange = onToggleParentalControl
            )
        }
    }
}

@Composable
private fun ShieldToggleRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTintColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    isLoading: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun ContentCategoriesCard(
    isAdultBlocked: Boolean,
    isGamblingBlocked: Boolean,
    isSocialBlocked: Boolean,
    isGamingBlocked: Boolean,
    updatingToggle: String?,
    onToggleCategory: (String, Boolean) -> Unit
) {
    NetNestCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.policies_categories_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            CategoryRow(
                icon = Icons.Default.Warning,
                iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                iconTintColor = MaterialTheme.colorScheme.onErrorContainer,
                title = stringResource(R.string.policies_category_adult),
                subtitle = stringResource(R.string.policies_category_adult_desc),
                isBlocked = isAdultBlocked,
                isLoading = updatingToggle == "adult",
                onToggle = { onToggleCategory("adult", !isAdultBlocked) }
            )

            CategoryRow(
                icon = Icons.Default.Star,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onTertiaryContainer,
                title = stringResource(R.string.policies_category_gambling),
                subtitle = stringResource(R.string.policies_category_gambling_desc),
                isBlocked = isGamblingBlocked,
                isLoading = updatingToggle == "gambling",
                onToggle = { onToggleCategory("gambling", !isGamblingBlocked) }
            )

            CategoryRow(
                icon = Icons.Default.Share,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onSecondaryContainer,
                title = stringResource(R.string.policies_category_social),
                subtitle = stringResource(R.string.policies_category_social_desc),
                isBlocked = isSocialBlocked,
                isLoading = updatingToggle == "social",
                onToggle = { onToggleCategory("social", !isSocialBlocked) }
            )

            CategoryRow(
                icon = Icons.Default.ThumbUp,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTintColor = MaterialTheme.colorScheme.onPrimaryContainer,
                title = stringResource(R.string.policies_category_gaming),
                subtitle = stringResource(R.string.policies_category_gaming_desc),
                isBlocked = isGamingBlocked,
                isLoading = updatingToggle == "gaming",
                onToggle = { onToggleCategory("gaming", !isGamingBlocked) }
            )
        }
    }
}

@Composable
private fun CategoryRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTintColor: Color,
    title: String,
    subtitle: String,
    isBlocked: Boolean,
    isLoading: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading) { onToggle() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Status pill badge
                NetNestStatusPill(
                    label = stringResource(
                        if (isBlocked) R.string.policies_category_blocked
                        else R.string.policies_category_allowed
                    ),
                    level = if (isBlocked) NetNestStatusLevel.OFFLINE else NetNestStatusLevel.ONLINE
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Switch(
                checked = isBlocked,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun CustomDomainRulesSection(
    rules: List<PolicyRuleUiModel>,
    allRulesCount: Int,
    blockedRulesCount: Int,
    allowedRulesCount: Int,
    activeFilter: RuleFilter,
    onFilterSelected: (RuleFilter) -> Unit,
    onAddRuleClick: () -> Unit,
    onDeleteRuleClick: (PolicyRuleUiModel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.policies_rules_section_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(R.string.policies_rules_count_badge, allRulesCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Button(
                onClick = onAddRuleClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("policies_add_rule_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.policies_add_rule_button),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // Filter chips with live counts
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = activeFilter == RuleFilter.ALL,
                onClick = { onFilterSelected(RuleFilter.ALL) },
                label = { Text(stringResource(R.string.policies_rules_filter_count_all, allRulesCount)) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors()
            )
            FilterChip(
                selected = activeFilter == RuleFilter.BLOCKED,
                onClick = { onFilterSelected(RuleFilter.BLOCKED) },
                label = { Text(stringResource(R.string.policies_rules_filter_count_blocked, blockedRulesCount)) },
                shape = RoundedCornerShape(12.dp)
            )
            FilterChip(
                selected = activeFilter == RuleFilter.ALLOWED,
                onClick = { onFilterSelected(RuleFilter.ALLOWED) },
                label = { Text(stringResource(R.string.policies_rules_filter_count_allowed, allowedRulesCount)) },
                shape = RoundedCornerShape(12.dp)
            )
        }

        if (rules.isEmpty()) {
            NetNestCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.policies_empty_rules_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.policies_empty_rules_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rules.forEach { rule ->
                    DomainRuleCard(
                        rule = rule,
                        onDelete = { onDeleteRuleClick(rule) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DomainRuleCard(
    rule: PolicyRuleUiModel,
    onDelete: () -> Unit
) {
    val isBlock = rule.isBlock

    NetNestCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.target,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (isBlock) R.string.policies_rule_desc_block
                        else R.string.policies_rule_desc_allow
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            NetNestStatusPill(
                label = stringResource(
                    if (isBlock) R.string.policies_rule_badge_blocked
                    else R.string.policies_rule_badge_allowed
                ),
                level = if (isBlock) NetNestStatusLevel.OFFLINE else NetNestStatusLevel.ONLINE,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("policies_delete_rule_btn_${rule.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
