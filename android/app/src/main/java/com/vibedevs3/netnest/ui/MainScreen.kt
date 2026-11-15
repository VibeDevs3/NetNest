package com.vibedevs3.netnest.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibedevs3.netnest.core.ui.components.NetNestBottomNavigationBar
import com.vibedevs3.netnest.core.ui.navigation.AppTab
import com.vibedevs3.netnest.core.ui.navigation.NavigationAnimations
import com.vibedevs3.netnest.feature.activity.ActivityScreen
import com.vibedevs3.netnest.feature.dashboard.ui.DashboardScreen
import com.vibedevs3.netnest.feature.dashboard.ui.LiteDashboardScreen
import com.vibedevs3.netnest.feature.devices.ui.DevicesScreen
import com.vibedevs3.netnest.feature.profiles.ui.ChildrenScreen
import com.vibedevs3.netnest.feature.settings.more.MoreScreen

/**
 * Main application navigation container hosting the 5 primary top-level destinations:
 * Home | Children | Devices | Activity | More
 *
 * Owns the global [NetNestBottomNavigationBar] and top-level [AppTab] selection state.
 * Uses Material 3 Fade-Through transition for tab switching.
 */
@Composable
fun MainScreen(
    onSignOut: () -> Unit,
    onConnectBox: () -> Unit,
    onPairAnotherBox: () -> Unit = onConnectBox,
    onNavigateToChildDetail: (Int) -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    onManageBoxProfile: () -> Unit,
    onNavigateToAccount: () -> Unit,
    modifier: Modifier = Modifier,
    isLiteMode: Boolean = false,
    initialTab: AppTab = AppTab.HOME
) {
    val visibleTabs = if (isLiteMode) listOf(AppTab.HOME, AppTab.MORE) else AppTab.entries
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }

    // Ensure selected tab is within visible tabs when switching modes
    if (selectedTab !in visibleTabs) {
        selectedTab = AppTab.HOME
    }

    val primaryTab = AppTab.HOME
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isDashboardVisible = lifecycleState == Lifecycle.State.RESUMED

    // When on secondary tabs and container is active, system back navigates to primary tab
    BackHandler(enabled = isDashboardVisible && selectedTab != primaryTab) {
        selectedTab = primaryTab
    }

    Scaffold(
        bottomBar = {
            NetNestBottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                tabs = visibleTabs
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { NavigationAnimations.tabFadeThroughTransition() },
                label = "main_tab_fade_through",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> {
                        if (isLiteMode) {
                            LiteDashboardScreen(
                                onConnectBox = onConnectBox,
                                onPairAnotherBox = onPairAnotherBox,
                                onManageBoxProfile = onManageBoxProfile
                            )
                        } else {
                            DashboardScreen(
                                onSignOut = onSignOut,
                                onConnectBox = onConnectBox,
                                onPairAnotherBox = onPairAnotherBox,
                                onManageBoxProfile = onManageBoxProfile,
                                onNavigateToChildDetail = onNavigateToChildDetail,
                                onNavigateToChildren = { selectedTab = AppTab.CHILDREN },
                                onNavigateToActivity = { selectedTab = AppTab.ACTIVITY }
                            )
                        }
                    }
                    AppTab.CHILDREN -> ChildrenScreen(
                        onNavigateToConnectBox = onConnectBox,
                        onNavigateToChildDetail = onNavigateToChildDetail
                    )
                    AppTab.DEVICES -> DevicesScreen(
                        onNavigateToConnectBox = onConnectBox
                    )
                    AppTab.ACTIVITY -> ActivityScreen(
                        onNavigateToConnectBox = onConnectBox
                    )
                    AppTab.MORE -> MoreScreen(
                        onNavigateToRouterGuide = onNavigateToRouterGuide,
                        onNavigateToBoxProfile = onManageBoxProfile,
                        onNavigateToAccount = onNavigateToAccount,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}
