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
    onNavigateToChildDetail: (Int) -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    onManageBoxProfile: () -> Unit,
    onNavigateToAccount: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: AppTab = AppTab.HOME
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isDashboardVisible = lifecycleState == Lifecycle.State.RESUMED

    // When on secondary tabs and Dashboard is the active top-level screen, system back navigates to Home
    BackHandler(enabled = isDashboardVisible && selectedTab != AppTab.HOME) {
        selectedTab = AppTab.HOME
    }

    Scaffold(
        bottomBar = {
            NetNestBottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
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
                    AppTab.HOME -> DashboardScreen(
                        onSignOut = onSignOut,
                        onConnectBox = onConnectBox,
                        onManageBoxProfile = onManageBoxProfile,
                        onNavigateToChildDetail = onNavigateToChildDetail,
                        onNavigateToDiagnostics = onNavigateToDiagnostics,
                        onNavigateToRouterGuide = onNavigateToRouterGuide,
                        onNavigateToAccount = onNavigateToAccount,
                        onNavigateToChildren = { selectedTab = AppTab.CHILDREN },
                        onNavigateToDevices = { selectedTab = AppTab.DEVICES },
                        onNavigateToActivity = { selectedTab = AppTab.ACTIVITY }
                    )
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
                        onNavigateToAccount = onNavigateToAccount,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}
