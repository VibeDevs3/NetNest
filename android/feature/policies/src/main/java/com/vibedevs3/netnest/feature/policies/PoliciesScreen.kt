package com.vibedevs3.netnest.feature.policies

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoliciesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToConnectBox: () -> Unit,
    viewModel: PoliciesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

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
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.policies_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.isBoxConnected) {
                        IconButton(onClick = { viewModel.refreshPolicies(isPullToRefresh = false) }) {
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
                            modifier = Modifier.height(48.dp)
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
                                )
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

    // Add Rule Dialog
    if (uiState.isAddingRule) {
        AddRuleDialog(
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isDeletingRule) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.policies_delete_rule_dialog_confirm))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDeleteRule() }) {
                    Text(stringResource(R.string.policies_delete_rule_dialog_cancel))
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.policies_safety_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // SafeSearch Toggle
            ShieldToggleRow(
                title = stringResource(R.string.policies_safesearch_title),
                subtitle = stringResource(R.string.policies_safesearch_desc),
                checked = safeSearchEnabled,
                isLoading = updatingToggle == "safesearch",
                onCheckedChange = onToggleSafeSearch
            )

            // SafeBrowsing Toggle
            ShieldToggleRow(
                title = stringResource(R.string.policies_safebrowsing_title),
                subtitle = stringResource(R.string.policies_safebrowsing_desc),
                checked = safeBrowsingEnabled,
                isLoading = updatingToggle == "safebrowsing",
                onCheckedChange = onToggleSafeBrowsing
            )

            // Parental Controls Toggle
            ShieldToggleRow(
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
    title: String,
    subtitle: String,
    checked: Boolean,
    isLoading: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isLoading) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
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
                title = stringResource(R.string.policies_category_adult),
                isBlocked = isAdultBlocked,
                isLoading = updatingToggle == "adult",
                onToggle = { onToggleCategory("adult", !isAdultBlocked) }
            )

            CategoryRow(
                title = stringResource(R.string.policies_category_gambling),
                isBlocked = isGamblingBlocked,
                isLoading = updatingToggle == "gambling",
                onToggle = { onToggleCategory("gambling", !isGamblingBlocked) }
            )

            CategoryRow(
                title = stringResource(R.string.policies_category_social),
                isBlocked = isSocialBlocked,
                isLoading = updatingToggle == "social",
                onToggle = { onToggleCategory("social", !isSocialBlocked) }
            )

            CategoryRow(
                title = stringResource(R.string.policies_category_gaming),
                isBlocked = isGamingBlocked,
                isLoading = updatingToggle == "gaming",
                onToggle = { onToggleCategory("gaming", !isGamingBlocked) }
            )
        }
    }
}

@Composable
private fun CategoryRow(
    title: String,
    isBlocked: Boolean,
    isLoading: Boolean,
    onToggle: () -> Unit
) {
    val blockedBadgeBg = MaterialTheme.colorScheme.errorContainer
    val blockedBadgeTextColor = MaterialTheme.colorScheme.onErrorContainer
    val allowedBadgeBg = Color(0xFF10B981).copy(alpha = 0.15f)
    val allowedBadgeTextColor = Color(0xFF047857)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isLoading) { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        // Pill badge
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isBlocked) blockedBadgeBg else allowedBadgeBg,
            modifier = Modifier.padding(end = 12.dp)
        ) {
            Text(
                text = stringResource(
                    if (isBlocked) R.string.policies_category_blocked
                    else R.string.policies_category_allowed
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isBlocked) blockedBadgeTextColor else allowedBadgeTextColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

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
    activeFilter: RuleFilter,
    onFilterSelected: (RuleFilter) -> Unit,
    onAddRuleClick: () -> Unit,
    onDeleteRuleClick: (PolicyRuleUiModel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.policies_rules_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Button(
                onClick = onAddRuleClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.policies_add_rule_button),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // Filter chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = activeFilter == RuleFilter.ALL,
                onClick = { onFilterSelected(RuleFilter.ALL) },
                label = { Text(stringResource(R.string.policies_rules_filter_all)) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors()
            )
            FilterChip(
                selected = activeFilter == RuleFilter.BLOCKED,
                onClick = { onFilterSelected(RuleFilter.BLOCKED) },
                label = { Text(stringResource(R.string.policies_rules_filter_blocked)) },
                shape = RoundedCornerShape(12.dp)
            )
            FilterChip(
                selected = activeFilter == RuleFilter.ALLOWED,
                onClick = { onFilterSelected(RuleFilter.ALLOWED) },
                label = { Text(stringResource(R.string.policies_rules_filter_allowed)) },
                shape = RoundedCornerShape(12.dp)
            )
        }

        if (rules.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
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
    val badgeBg = if (isBlock) MaterialTheme.colorScheme.errorContainer else Color(0xFF10B981).copy(alpha = 0.15f)
    val badgeTextColor = if (isBlock) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF047857)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.target,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeBg,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isBlock) R.string.policies_rule_badge_blocked
                        else R.string.policies_rule_badge_allowed
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeTextColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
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

@Composable
private fun AddRuleDialog(
    targetInput: String,
    selectedAction: String,
    targetError: String?,
    isSubmitting: Boolean,
    onTargetChange: (String) -> Unit,
    onActionChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.policies_add_rule_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = onTargetChange,
                    label = { Text(stringResource(R.string.policies_add_rule_domain_label)) },
                    placeholder = { Text(stringResource(R.string.policies_add_rule_domain_placeholder)) },
                    isError = targetError != null,
                    supportingText = if (targetError != null) {
                        { Text(targetError, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.policies_add_rule_action_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val isBlock = selectedAction == "block"
                        OutlinedButton(
                            onClick = { onActionChange("block") },
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isBlock) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.policies_rule_action_block),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        val isAllow = selectedAction == "allow"
                        OutlinedButton(
                            onClick = { onActionChange("allow") },
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isAllow) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF10B981).copy(alpha = 0.15f),
                                    contentColor = Color(0xFF047857)
                                )
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.policies_rule_action_allow),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.policies_add_rule_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.policies_add_rule_cancel))
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}
