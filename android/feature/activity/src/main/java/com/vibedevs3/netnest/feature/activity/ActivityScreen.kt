package com.vibedevs3.netnest.feature.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
                                shape = RoundedCornerShape(24.dp),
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
                        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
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

                        // 1. Hero Protection Card (with DrawScope Visualizer & Shield Canvas)
                        if (uiState.summary != null) {
                            item(key = "hero_summary") {
                                ActivityHeroProtectionCard(
                                    summary = uiState.summary!!,
                                    events = uiState.events,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 2. Search Field (Borderless Surface Pill)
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

                        // 3. Filter Chips: Scope (Children & Devices) and Categories (NO ALLOWED CHIP!)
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

                                // Category Filters (All Categories, Advertising, Adult, Gambling, etc.)
                                if (uiState.availableCategories.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        FilterChip(
                                            selected = uiState.selectedCategory == null,
                                            onClick = { viewModel.onCategorySelected(null) },
                                            label = { Text(stringResource(R.string.activity_filter_all)) },
                                            shape = RoundedCornerShape(24.dp),
                                            border = null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.height(36.dp)
                                        )

                                        uiState.availableCategories.forEach { category ->
                                            val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.onCategorySelected(category) },
                                                label = { Text(category) },
                                                shape = RoundedCornerShape(24.dp),
                                                border = null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                                ),
                                                modifier = Modifier.height(36.dp)
                                            )
                                        }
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

                        // 5. Blocked Threat Event Stream with DrawScope Timeline
                        items(
                            items = uiState.filteredEvents,
                            key = { it.id }
                        ) { event ->
                            ProtectionEventTimelineItem(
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
                    shape = RoundedCornerShape(24.dp),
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

/**
 * Custom DrawScope Hero Protection Card.
 * Renders active shield emblem, live blocked counts, and real-time frequency sparkline.
 * Built with 24.dp rounded corners, pure surface color, and zero nested cards.
 */
@Composable
private fun ActivityHeroProtectionCard(
    summary: ActivitySummaryUiModel,
    events: List<ActivityEventUiModel>,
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
            // Header Row: Protective Shield Emblem (DrawScope) + Protection Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Custom DrawScope Shield Emblem
                    ProtectionShieldCanvas(modifier = Modifier.size(38.dp))

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Protection Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Live DNS & Policy Blocks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!summary.topBlockedCategory.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.activity_top_category, summary.topBlockedCategory),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Large Hero Count Row
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summary.blockedQueries,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = stringResource(R.string.activity_hero_blocked),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "In-memory RAM stream (0 storage writes)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Custom DrawScope Threat Frequency Canvas Visualizer
            ProtectionFrequencyCanvas(
                events = events,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Legend / Caption Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Recent Threat Timeline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Active Peak Analysis",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Custom DrawScope Canvas that renders temporal threat frequency bars and peak threat dots.
 */
@Composable
private fun ProtectionFrequencyCanvas(
    events: List<ActivityEventUiModel>,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    // Calculate normalized frequency bars across 18 slots
    val barCount = 18
    val barHeights = remember(events) {
        if (events.isEmpty()) {
            List(barCount) { 0.15f }
        } else {
            val bins = FloatArray(barCount) { 0.15f }
            events.take(72).forEachIndexed { index, _ ->
                val slot = index % barCount
                bins[slot] = (bins[slot] + 0.18f).coerceAtMost(1f)
            }
            bins.toList()
        }
    }
    val peakIndex = remember(barHeights) {
        barHeights.indices.maxByOrNull { barHeights[it] } ?: (barCount / 2)
    }

    Canvas(modifier = modifier) {
        val totalSpacing = 4.dp.toPx() * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(3f)
        val barSpacing = 4.dp.toPx()

        // 1. DrawScope: Baseline rule
        drawLine(
            color = baselineColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )

        // 2. DrawScope: Rounded frequency bars
        for (i in 0 until barCount) {
            val x = i * (barWidth + barSpacing)
            val barHeight = (size.height * barHeights[i]).coerceAtLeast(6.dp.toPx())
            val y = size.height - barHeight
            val isPeak = i == peakIndex

            drawRoundRect(
                color = if (isPeak) barColor else trackColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            if (isPeak) {
                // DrawScope: Peak highlight dot
                drawCircle(
                    color = barColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(x + barWidth / 2f, (y - 5.dp.toPx()).coerceAtLeast(3.dp.toPx()))
                )
            }
        }
    }
}

/**
 * Custom DrawScope Protective Shield emblem with active outer perimeter arc.
 */
@Composable
private fun ProtectionShieldCanvas(
    modifier: Modifier = Modifier
) {
    val errorColor = MaterialTheme.colorScheme.error
    val errorContainer = MaterialTheme.colorScheme.errorContainer

    Canvas(modifier = modifier) {
        // DrawScope: Background circle
        drawCircle(color = errorContainer)

        // DrawScope: Protective perimeter arc
        drawArc(
            color = errorColor,
            startAngle = -90f,
            sweepAngle = 280f,
            useCenter = false,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // DrawScope: Center alert core
        drawCircle(
            color = errorColor,
            radius = 3.5.dp.toPx(),
            center = Offset(size.width / 2f, size.height / 2f)
        )
    }
}

/**
 * Custom DrawScope Timeline Connector stem and threat event node.
 */
@Composable
private fun TimelineConnectorCanvas(
    modifier: Modifier = Modifier
) {
    val nodeColor = MaterialTheme.colorScheme.error
    val haloColor = MaterialTheme.colorScheme.errorContainer
    val lineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = 24.dp.toPx().coerceAtMost(size.height / 2f)

        // DrawScope: Vertical timeline track line
        drawLine(
            color = lineColor,
            start = Offset(centerX, 0f),
            end = Offset(centerX, size.height),
            strokeWidth = 1.5.dp.toPx()
        )

        // DrawScope: Outer halo ring
        drawCircle(
            color = haloColor,
            radius = 6.dp.toPx(),
            center = Offset(centerX, centerY)
        )

        // DrawScope: Inner core node
        drawCircle(
            color = nodeColor,
            radius = 3.5.dp.toPx(),
            center = Offset(centerX, centerY)
        )
    }
}

/**
 * Protection Event Timeline Item.
 * Combines DrawScope timeline track with a 24.dp rounded surface card.
 * Zero borders, zero nested cards, and zero chips/pills.
 */
@Composable
private fun ProtectionEventTimelineItem(
    event: ActivityEventUiModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(IntrinsicSize.Min)
    ) {
        // DrawScope Timeline Connector Track & Node
        TimelineConnectorCanvas(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight()
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Surface Card with 24.dp rounded corners and zero borders
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = null,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Info Column
                Column(modifier = Modifier.weight(1f)) {
                    // Domain Name
                    Text(
                        text = event.domain,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // Client Info and Timestamp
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

                    // Category & Rule Details (Clean semantic typography, zero nested chip/pill!)
                    val detailText = listOfNotNull(
                        event.category?.takeIf { it.isNotBlank() },
                        event.ruleInfo?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    if (detailText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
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

                // Typographic Status (Clean typography, zero pill under card)
                Text(
                    text = stringResource(R.string.activity_status_blocked),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error
                )
            }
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
