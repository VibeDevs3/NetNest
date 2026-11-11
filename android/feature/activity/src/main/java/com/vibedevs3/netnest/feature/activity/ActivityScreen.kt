package com.vibedevs3.netnest.feature.activity

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.components.NetNestTopBarActionButton
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.feature.activity.model.ActivityEventUiModel
import com.vibedevs3.netnest.feature.activity.model.ClearActivityScope
import com.vibedevs3.netnest.feature.activity.viewmodel.ActivityViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    val hasChildren = uiState.childrenOptions.size > 1
    val hasDevices = uiState.deviceOptions.size > 1
    val showScopeToggle = hasChildren && hasDevices

    var activeFilterScope by remember(uiState.selectedDeviceId, uiState.selectedChildId, hasChildren, hasDevices) {
        mutableStateOf(
            when {
                uiState.selectedDeviceId != null -> ActivityFilterScope.DEVICES
                uiState.selectedChildId != null -> ActivityFilterScope.CHILDREN
                hasChildren -> ActivityFilterScope.CHILDREN
                else -> ActivityFilterScope.DEVICES
            }
        )
    }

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
                        icon = Icons.Rounded.Delete,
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            when {
                !uiState.isBoxConnected -> {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_netnest_box,
                        title = stringResource(R.string.activity_unconnected_title),
                        subtitle = stringResource(R.string.activity_unconnected_desc),
                        action = {
                            Button(
                                onClick = onNavigateToConnectBox,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = stringResource(R.string.activity_connect_button),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // 1. Inline Error Banner (when previous data exists and refresh fails)
                        if (uiState.errorMessage != null && uiState.events.isNotEmpty()) {
                            ActivitySyncErrorBanner(
                                message = uiState.errorMessage!!.asString(),
                                onRetry = { viewModel.retry() },
                                onDismiss = { viewModel.dismissErrorMessage() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        // 2. Fixed Segmented Scope Selector (Children vs Devices) - Pinned, NOT in scrollable area
                        if (showScopeToggle) {
                            Spacer(modifier = Modifier.height(8.dp))
                            ActivityScopeSegmentedBar(
                                selectedScope = activeFilterScope,
                                onScopeSelected = { newScope ->
                                    if (activeFilterScope != newScope) {
                                        activeFilterScope = newScope
                                        // Clear filter from previous scope to avoid hidden conflicting filters
                                        if (newScope == ActivityFilterScope.CHILDREN && uiState.selectedDeviceId != null) {
                                            viewModel.onDeviceFilterSelected(null)
                                        } else if (newScope == ActivityFilterScope.DEVICES && uiState.selectedChildId != null) {
                                            viewModel.onChildFilterSelected(null)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 3. Scope-Specific Filter Pills (Children OR Devices) - Pinned, always accessible
                        if (activeFilterScope == ActivityFilterScope.CHILDREN && uiState.childrenOptions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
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
                                        child.name
                                    }
                                    ActivityFilterPill(
                                        label = label,
                                        isSelected = isSelected,
                                        onClick = { viewModel.onChildFilterSelected(child.id) },
                                        leadingIcon = {
                                            if (child.id != null) {
                                                if (child.avatarResId != null) {
                                                    Image(
                                                        painter = painterResource(child.avatarResId),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        } else if (activeFilterScope == ActivityFilterScope.DEVICES && uiState.deviceOptions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                            ) {
                                uiState.deviceOptions.forEach { dev ->
                                    val isSelected = uiState.selectedDeviceId == dev.id
                                    val label = if (dev.id == null) {
                                        stringResource(R.string.activity_filter_all_devices)
                                    } else {
                                        dev.name
                                    }
                                    val iconRes = if (dev.id == null) {
                                        null
                                    } else {
                                        DeviceIconHelper.getDeviceIconRes(dev.category)
                                    }
                                    ActivityFilterPill(
                                        label = label,
                                        isSelected = isSelected,
                                        onClick = { viewModel.onDeviceFilterSelected(dev.id) },
                                        leadingIcon = {
                                            iconRes?.let {
                                                Icon(
                                                    imageVector = ImageVector.vectorResource(it),
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.onTertiary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                        selectedContentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                }
                            }
                        }

                        // 4. Category Filter Chips (when available) - Pinned, always accessible
                        if (uiState.availableCategories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                            ) {
                                ActivityFilterPill(
                                    label = stringResource(R.string.activity_filter_all_categories),
                                    isSelected = uiState.selectedCategory == null,
                                    count = uiState.events.size,
                                    onClick = { viewModel.onCategorySelected(null) },
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedContentColor = MaterialTheme.colorScheme.onSecondary
                                )

                                uiState.availableCategories.forEach { category ->
                                    val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                                    val count = uiState.events.count { it.category.equals(category, ignoreCase = true) }
                                    ActivityFilterPill(
                                        label = category,
                                        isSelected = isSelected,
                                        count = count,
                                        onClick = { viewModel.onCategorySelected(category) },
                                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                        selectedContentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 5. Scrollable Content Area (Only the log cards / empty states scroll)
                        LazyColumn(
                            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            when {
                                // Initial full-screen loading when first opening with zero events
                                uiState.isLoading && uiState.events.isEmpty() -> {
                                    item(key = "loading_state") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LoadingIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(40.dp),
                                                polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons
                                            )
                                        }
                                    }
                                }

                                // Initial load failure with zero events
                                uiState.errorMessage != null && uiState.events.isEmpty() -> {
                                    item(key = "initial_error_state") {
                                        ActivityFullScreenError(
                                            errorMessage = uiState.errorMessage!!,
                                            onRetry = { viewModel.retry() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp, vertical = 24.dp)
                                        )
                                    }
                                }

                                // Entire household has 0 blocked events (unfiltered clean slate)
                                uiState.isUnfilteredEmpty -> {
                                    item(key = "unfiltered_empty_state") {
                                        ActivityUnfilteredEmptyCard(
                                            onRefresh = { viewModel.loadActivityData(isPullToRefresh = true) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                        )
                                    }
                                }

                                // A specific filter is selected (Device, Child, or Category) but has 0 events
                                uiState.filteredEvents.isEmpty() -> {
                                    item(key = "filtered_empty_state") {
                                        val (emptyTitle, emptyDesc) = when {
                                            uiState.selectedDeviceId != null -> {
                                                val devName = uiState.deviceOptions.firstOrNull { it.id == uiState.selectedDeviceId }?.name ?: "Selected Device"
                                                stringResource(R.string.activity_empty_filtered_title) to
                                                    stringResource(R.string.activity_empty_filtered_device_desc, devName)
                                            }
                                            uiState.selectedChildId != null -> {
                                                val childName = uiState.childrenOptions.firstOrNull { it.id == uiState.selectedChildId }?.name ?: "Selected Child"
                                                stringResource(R.string.activity_empty_filtered_title) to
                                                    stringResource(R.string.activity_empty_filtered_child_desc, childName)
                                            }
                                            uiState.selectedCategory != null -> {
                                                stringResource(R.string.activity_empty_filtered_title) to
                                                    stringResource(R.string.activity_empty_filtered_category_desc, uiState.selectedCategory!!)
                                            }
                                            else -> stringResource(R.string.activity_empty_title) to stringResource(R.string.activity_empty_desc)
                                        }

                                        ActivityFilteredEmptyCard(
                                            title = emptyTitle,
                                            description = emptyDesc,
                                            buttonText = stringResource(R.string.activity_empty_show_all),
                                            onClearFilter = {
                                                if (uiState.selectedDeviceId != null) {
                                                    viewModel.onDeviceFilterSelected(null)
                                                } else if (uiState.selectedChildId != null) {
                                                    viewModel.onChildFilterSelected(null)
                                                } else if (uiState.selectedCategory != null) {
                                                    viewModel.onCategorySelected(null)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                    }
                                }

                                // Commercial Activity Log Event Cards
                                else -> {
                                    items(
                                        items = uiState.filteredEvents,
                                        key = { it.id }
                                    ) { event ->
                                        ProtectionEventCard(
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
            }
        }
    }

    // Clear Activity Bottom Sheet (Unified NetNestModalBottomSheet)
    if (uiState.showClearDialog) {
        ClearActivityBottomSheet(
            targetScope = uiState.clearTargetScope,
            isClearing = uiState.isClearing,
            onConfirm = { viewModel.confirmClearActivity() },
            onDismiss = { viewModel.onDismissClearDialog() }
        )
    }
}

/**
 * Filtered Empty Card displayed below the persistent filter chips
 * when the selected child, device, or category yields 0 blocked events.
 * Keeps all filter chips immediately accessible so the user is never trapped.
 */
@Composable
private fun ActivityFilteredEmptyCard(
    title: String,
    description: String,
    buttonText: String,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onClearFilter,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

/**
 * Unfiltered empty card displayed when the entire household network has zero blocked events.
 * Features the custom empty state artwork with rounded surface card and refresh action.
 */
@Composable
private fun ActivityUnfilteredEmptyCard(
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_empty_activity),
                contentDescription = null,
                modifier = Modifier
                    .size(width = 200.dp, height = 135.dp)
                    .padding(bottom = 16.dp)
            )

            Text(
                text = stringResource(R.string.activity_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.activity_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.activity_refresh),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

/**
 * Commercial Protection Event Card.
 * Clean, flat surface card following industry-standard activity/security logs (e.g., eero, NextDNS, AdGuard).
 * Features:
 * - Surface container background (MaterialTheme.colorScheme.surface) with zero borders and zero nested cards
 * - 40dp circular block emblem with soft error container tint
 * - Clear typographic hierarchy: prominent domain name, metadata subtitle (device/child • relative time), and subtle category
 * - Pill badge for status / repeat burst count
 */
@Composable
private fun ProtectionEventCard(
    event: ActivityEventUiModel,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Block Status Emblem (40dp circular container with subtle error tint)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_block),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Main Info Column
            Column(modifier = Modifier.weight(1f)) {
                // Domain Name
                Text(
                    text = event.domain,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Client Info • Relative Timestamp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = event.clientInfo,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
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

                // Category Tag (if present and non-blank)
                val detailText = listOfNotNull(
                    event.category?.takeIf { it.isNotBlank() },
                    event.ruleInfo?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                if (detailText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Trailing Status Pill Badge (with repeat count if > 1)
            val badgeText = if (event.repeatCount > 1) {
                "${event.repeatCount}× ${stringResource(R.string.activity_status_blocked)}"
            } else {
                stringResource(R.string.activity_status_blocked)
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.error
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Material 3 Expressive full-screen error state for activity.
 * Features an expressive squircle emblem container, clear hierarchy,
 * non-technical guidance, and a prominent 48dp retry action with pill corners.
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
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(50))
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
        shape = RoundedCornerShape(20.dp),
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

/**
 * Modern tactile pill chip for activity filter options.
 * Renders a distinct pill container in both selected (accent) and unselected (surfaceContainerHigh)
 * states with crisp typography, smooth touch feedback, and optional embedded count bubble.
 * Never renders as bare floating text.
 */
@Composable
private fun ActivityFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    count: Int? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isSelected) selectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (isSelected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
        border = null,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) selectedContentColor else MaterialTheme.colorScheme.onSurface
            )
            if (count != null && count > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) selectedContentColor.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Filter scope enum distinguishing Children profile filters from Device filters.
 */
private enum class ActivityFilterScope {
    CHILDREN,
    DEVICES
}

/**
 * Material 3 Expressive Segmented Scope Switcher.
 * Provides an intuitive, pill-shaped selector between Children filters and Device filters.
 * Uses the bottom nav tab filled icons for Children and Devices with full pill geometry.
 */
@Composable
private fun ActivityScopeSegmentedBar(
    selectedScope: ActivityFilterScope,
    onScopeSelected: (ActivityFilterScope) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Children Scope Segment
            val isChildren = selectedScope == ActivityFilterScope.CHILDREN
            val childrenBgColor by animateColorAsState(
                targetValue = if (isChildren) MaterialTheme.colorScheme.surface else Color.Transparent,
                label = "children_segment_bg"
            )
            val childrenContentColor by animateColorAsState(
                targetValue = if (isChildren) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "children_segment_content"
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = childrenBgColor,
                contentColor = childrenContentColor,
                border = null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .clickable { onScopeSelected(ActivityFilterScope.CHILDREN) }
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_nav_children_filled),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.activity_scope_children),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isChildren) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            // Devices Scope Segment
            val isDevices = selectedScope == ActivityFilterScope.DEVICES
            val devicesBgColor by animateColorAsState(
                targetValue = if (isDevices) MaterialTheme.colorScheme.surface else Color.Transparent,
                label = "devices_segment_bg"
            )
            val devicesContentColor by animateColorAsState(
                targetValue = if (isDevices) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "devices_segment_content"
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = devicesBgColor,
                contentColor = devicesContentColor,
                border = null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .clickable { onScopeSelected(ActivityFilterScope.DEVICES) }
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_nav_devices_filled),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.activity_scope_devices),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isDevices) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * NetNest Bottom Sheet for confirming protection history deletion.
 * Replaces standard AlertDialog with the unified NetNestModalBottomSheet pattern.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClearActivityBottomSheet(
    targetScope: ClearActivityScope?,
    isClearing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    NetNestModalBottomSheet(
        onDismissRequest = { if (!isClearing) onDismiss() }
    ) {
        val titleText = stringResource(R.string.activity_clear_dialog_title)
        val descText = when (targetScope) {
            is ClearActivityScope.Profile -> stringResource(R.string.activity_clear_dialog_desc_profile, targetScope.profileName)
            is ClearActivityScope.Device -> stringResource(R.string.activity_clear_dialog_desc_device, targetScope.deviceName)
            else -> stringResource(R.string.activity_clear_dialog_desc_all)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = descText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onConfirm,
                enabled = !isClearing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                if (isClearing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onError,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.activity_clear_confirm),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                enabled = !isClearing,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = stringResource(R.string.activity_clear_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
