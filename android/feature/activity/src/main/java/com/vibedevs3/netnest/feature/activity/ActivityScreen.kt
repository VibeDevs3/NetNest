package com.vibedevs3.netnest.feature.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.components.NetNestTopBarActionButton
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.feature.activity.model.ActivityEventUiModel
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
import com.vibedevs3.netnest.feature.activity.model.ActivitySummaryUiModel
import com.vibedevs3.netnest.feature.activity.model.ClearActivityScope

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    viewModel: ActivityViewModel = hiltViewModel(),
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToConnectBox: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val pullToRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.asString(context))
            viewModel.dismissUserMessage()
        }
    }

    Scaffold(
        topBar = {
            val topBarActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                if (uiState.isBoxConnected && uiState.events.isNotEmpty()) {
                    NetNestTopBarActionButton(
                        icon = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.activity_clear_button),
                        onClick = {
                            val scope = when {
                                uiState.selectedChildId != null -> {
                                    val name = uiState.childrenOptions.firstOrNull { it.id == uiState.selectedChildId }?.name ?: "Child"
                                    ClearActivityScope.Profile(uiState.selectedChildId!!, name)
                                }
                                uiState.selectedDeviceId != null -> {
                                    val name = uiState.deviceOptions.firstOrNull { it.id == uiState.selectedDeviceId }?.name ?: "Device"
                                    ClearActivityScope.Device(uiState.selectedDeviceId!!, name)
                                }
                                else -> ClearActivityScope.All
                            }
                            viewModel.onShowClearDialog(scope)
                        }
                    )
                }
            }

            if (onNavigateBack != null) {
                NetNestSecondaryTopAppBar(
                    title = stringResource(R.string.activity_title),
                    onNavigateBack = onNavigateBack,
                    actions = topBarActions
                )
            } else {
                NetNestTopAppBar(
                    title = stringResource(R.string.activity_title),
                    actions = topBarActions
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadActivityData(isPullToRefresh = true) },
            contentAlignment = Alignment.TopCenter,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    containerColor = MaterialTheme.colorScheme.primary,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !uiState.isBoxConnected -> {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
                        title = stringResource(R.string.activity_unconnected_title),
                        subtitle = stringResource(R.string.activity_unconnected_desc),
                        action = {
                            Button(
                                onClick = onNavigateToConnectBox,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(stringResource(R.string.activity_connect_button))
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                uiState.isLoading && uiState.events.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                uiState.errorMessage != null && uiState.events.isEmpty() -> {
                    ActivityFullScreenError(
                        errorMessage = uiState.errorMessage!!,
                        onRetry = { viewModel.retry() },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                uiState.isContentEmpty -> {
                    NetNestEmptyState(
                        illustrationResId = R.drawable.img_empty_activity,
                        title = stringResource(R.string.activity_empty_title),
                        subtitle = stringResource(R.string.activity_empty_desc),
                        illustrationModifier = Modifier
                            .size(width = 220.dp, height = 150.dp)
                            .padding(bottom = 16.dp),
                        action = {
                            OutlinedButton(
                                onClick = { viewModel.loadActivityData(isPullToRefresh = true) },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.activity_refresh))
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // 0. Inline Error Banner (when cached events exist and refresh failed)
                        if (uiState.errorMessage != null) {
                            item(key = "inline_error_banner") {
                                ActivitySyncErrorBanner(
                                    message = uiState.errorMessage!!.asString(),
                                    onRetry = { viewModel.retry() },
                                    onDismiss = { viewModel.dismissErrorMessage() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 1. Hero Summary Card
                        if (uiState.summary != null) {
                            item(key = "hero_summary") {
                                ActivitySummaryHeroCard(
                                    summary = uiState.summary!!,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 2. Search Field
                        item(key = "search_bar") {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.activity_search_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.onSearchQueryChanged("") },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.activity_search_clear),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }

                        // 3. Filter Chips: Child Scope, Device Scope, Status, and Categories
                        item(key = "filter_chips") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Scope Filters: Children & Devices
                                if (uiState.childrenOptions.size > 1 || uiState.deviceOptions.size > 1) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        uiState.childrenOptions.forEach { child ->
                                            val isSelected = uiState.selectedChildId == child.id
                                            val label = if (child.id == null) {
                                                stringResource(R.string.activity_filter_all_children)
                                            } else {
                                                stringResource(R.string.activity_filter_child, child.name)
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.onChildFilterSelected(child.id) },
                                                label = { Text(label) },
                                                shape = RoundedCornerShape(24.dp),
                                                border = null,
                                                leadingIcon = if (child.id != null) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Person,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.height(36.dp)
                                            )
                                        }

                                        uiState.deviceOptions.forEach { dev ->
                                            val isSelected = uiState.selectedDeviceId == dev.id
                                            val label = if (dev.id == null) {
                                                stringResource(R.string.activity_filter_all_devices)
                                            } else {
                                                stringResource(R.string.activity_filter_device, dev.name)
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.onDeviceFilterSelected(dev.id) },
                                                label = { Text(label) },
                                                shape = RoundedCornerShape(24.dp),
                                                border = null,
                                                leadingIcon = if (dev.id != null) {
                                                    {
                                                        Icon(
                                                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_router),
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                                ),
                                                modifier = Modifier.height(36.dp)
                                            )
                                        }
                                    }
                                }

                                // Status and Category Filters
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp)
                                ) {
                                    val hasAllowedEvents = uiState.events.any { !it.isBlocked }

                                    FilterChip(
                                        selected = uiState.selectedFilter == ActivityFilterType.ALL,
                                        onClick = { viewModel.onFilterSelected(ActivityFilterType.ALL) },
                                        label = { Text(stringResource(R.string.activity_filter_all)) },
                                        shape = RoundedCornerShape(24.dp),
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier.height(36.dp)
                                    )

                                    if (hasAllowedEvents) {
                                        FilterChip(
                                            selected = uiState.selectedFilter == ActivityFilterType.BLOCKED_ONLY,
                                            onClick = { viewModel.onFilterSelected(ActivityFilterType.BLOCKED_ONLY) },
                                            label = { Text(stringResource(R.string.activity_filter_blocked)) },
                                            shape = RoundedCornerShape(24.dp),
                                            border = null,
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                            ),
                                            modifier = Modifier.height(36.dp)
                                        )

                                        FilterChip(
                                            selected = uiState.selectedFilter == ActivityFilterType.ALLOWED_ONLY,
                                            onClick = { viewModel.onFilterSelected(ActivityFilterType.ALLOWED_ONLY) },
                                            label = { Text(stringResource(R.string.activity_filter_allowed)) },
                                            shape = RoundedCornerShape(24.dp),
                                            border = null,
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.height(36.dp)
                                        )
                                    }

                                    uiState.availableCategories.forEach { category ->
                                        val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.onCategorySelected(category) },
                                            label = { Text(category) },
                                            shape = RoundedCornerShape(24.dp),
                                            border = null,
                                            modifier = Modifier.height(36.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Empty search results
                        if (uiState.isSearchEmpty) {
                            item(key = "empty_search") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.activity_empty_search_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.activity_empty_search_desc, uiState.searchQuery),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.onSearchQueryChanged("") },
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(stringResource(R.string.activity_search_clear))
                                    }
                                }
                            }
                        }

                        // 5. Query Log Items
                        items(
                            items = uiState.filteredEvents,
                            key = { it.id }
                        ) { event ->
                            ActivityEventCard(
                                event = event,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Clear Activity Confirmation Dialog
    if (uiState.showClearDialog) {
        val titleText = stringResource(R.string.activity_clear_dialog_title)
        val descText = when (val s = uiState.clearTargetScope) {
            is ClearActivityScope.All -> stringResource(R.string.activity_clear_dialog_desc_all)
            is ClearActivityScope.Profile -> stringResource(R.string.activity_clear_dialog_desc_profile, s.profileName)
            is ClearActivityScope.Device -> stringResource(R.string.activity_clear_dialog_desc_device, s.deviceName)
        }

        AlertDialog(
            onDismissRequest = { viewModel.onDismissClearDialog() },
            title = {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = descText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmClearActivity() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (uiState.isClearing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.activity_clear_confirm))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onDismissClearDialog() },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.activity_clear_cancel))
                }
            },
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
private fun ActivitySummaryHeroCard(
    summary: ActivitySummaryUiModel,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header row with title and top blocked category insight (clean typography, zero nested cards)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.activity_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!summary.topBlockedCategory.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.activity_top_category, summary.topBlockedCategory),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3-metric statistics row (clean typography, zero nested cards/surfaces)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Metric 1: Total Queries
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = summary.totalQueries,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.activity_hero_total),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Metric 2: Blocked Queries
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = summary.blockedQueries,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.activity_hero_block_rate, summary.blockRatePercentage),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Metric 3: Allowed Queries
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = summary.allowedQueries,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.activity_hero_allowed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityEventCard(
    event: ActivityEventUiModel,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Status Icon Squircle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (event.isBlocked) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    )
            ) {
                Icon(
                    imageVector = if (event.isBlocked) Icons.Default.Close else Icons.Default.Check,
                    contentDescription = null,
                    tint = if (event.isBlocked) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Main Info Column
            Column(modifier = Modifier.weight(1f)) {
                // Top row: Domain Name
                Text(
                    text = event.domain,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                // Metadata: Device / IP and Time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = event.clientInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = event.formattedTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Category & Rule Reason (Clean inline semantic typography, ZERO nested chip/pill!)
                val detailText = listOfNotNull(
                    event.category?.takeIf { it.isNotBlank() },
                    event.ruleInfo?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                if (detailText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (event.isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Clean typographic status label (NOT a chip or pill under the card!)
            Text(
                text = if (event.isBlocked) stringResource(R.string.activity_status_blocked)
                else stringResource(R.string.activity_status_allowed),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (event.isBlocked) FontWeight.Bold else FontWeight.SemiBold,
                color = if (event.isBlocked) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Material 3 Expressive full-screen error state for activity.
 * Features an expressive squircle emblem container, clear hierarchy,
 * non-technical guidance, and a prominent 48dp retry action.
 */
@Composable
private fun ActivityFullScreenError(
    errorMessage: UiText,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.activity_error_fullscreen_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = errorMessage.asString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedButton(
            onClick = onRetry,
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.activity_retry),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * Material 3 Expressive inline error banner for activity stream.
 * Displayed when cached data exists and a refresh/sync fails.
 * Sits gracefully at the top of the event list with an immediate retry CTA and dismiss button.
 */
@Composable
private fun ActivitySyncErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.activity_error_banner_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = stringResource(R.string.activity_retry),
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.activity_error_dismiss),
                    tint = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
