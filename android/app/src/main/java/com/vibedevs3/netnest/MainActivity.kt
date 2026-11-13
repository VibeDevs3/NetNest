package com.vibedevs3.netnest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vibedevs3.netnest.core.ui.theme.NetNestTheme
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import com.vibedevs3.netnest.feature.activity.ActivityScreen
import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import com.vibedevs3.netnest.feature.auth.navigation.ProfileSetupRoute
import com.vibedevs3.netnest.feature.auth.ui.AuthScreen
import com.vibedevs3.netnest.feature.auth.ui.OnboardingScreen
import com.vibedevs3.netnest.feature.auth.ui.ProfileSetupScreen
import com.vibedevs3.netnest.core.ui.navigation.NavigationAnimations
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import com.vibedevs3.netnest.ui.MainScreen
import androidx.navigation.toRoute
import com.vibedevs3.netnest.feature.devices.ui.DevicesScreen
import com.vibedevs3.netnest.feature.profiles.ui.ChildProfileScreen
import com.vibedevs3.netnest.feature.profiles.ui.ChildrenScreen
import com.vibedevs3.netnest.feature.profiles.navigation.ChildProfileDetailRoute
import com.vibedevs3.netnest.feature.profiles.navigation.PairKidsAppRoute
import com.vibedevs3.netnest.feature.profiles.ui.PairKidsAppScreen
import com.vibedevs3.netnest.feature.settings.AccountRoute
import com.vibedevs3.netnest.feature.settings.EditProfileRoute
import com.vibedevs3.netnest.feature.settings.account.EditProfileScreen
import com.vibedevs3.netnest.feature.settings.BoxProfileRoute
import com.vibedevs3.netnest.feature.settings.DiagnosticsRoute
import com.vibedevs3.netnest.feature.settings.RouterDnsGuideRoute
import com.vibedevs3.netnest.feature.settings.account.AccountScreen
import com.vibedevs3.netnest.feature.settings.boxprofile.BoxProfileScreen
import com.vibedevs3.netnest.feature.settings.diagnostics.DiagnosticsScreen
import com.vibedevs3.netnest.feature.settings.guide.RouterDnsGuideScreen
import com.vibedevs3.netnest.feature.settings.more.MoreScreen
import com.vibedevs3.netnest.feature.setup.ConnectBoxRoute
import com.vibedevs3.netnest.feature.setup.ConnectBoxScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

sealed interface StartupAuthState {
    data object Loading : StartupAuthState
    data class Authenticated(
        val user: CloudUser,
        val profile: UserProfile? = null
    ) : StartupAuthState
    data class Error(val message: String? = null) : StartupAuthState
    data object Unauthenticated : StartupAuthState
}

object StartupRouting {
    fun determineStartDestination(
        onboardingResult: Result<Boolean>?,
        authState: StartupAuthState
    ): Any? {
        if (onboardingResult == null || onboardingResult.isFailure || authState is StartupAuthState.Loading || authState is StartupAuthState.Error) {
            return null
        }
        val isOnboardingCompleted = onboardingResult.getOrNull() == true
        if (!isOnboardingCompleted) return OnboardingRoute
        return when (authState) {
            is StartupAuthState.Authenticated -> {
                if (!authState.user.isEmailVerified && authState.user.provider == "password") {
                    AuthRoute
                } else if (authState.profile != null && authState.profile.isProfileComplete) {
                    DashboardRoute
                } else {
                    ProfileSetupRoute
                }
            }
            is StartupAuthState.Unauthenticated -> AuthRoute
            StartupAuthState.Loading, is StartupAuthState.Error -> null
        }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appSettingsRepository: AppSettingsRepository

    @Inject
    lateinit var cloudAuthRepository: CloudAuthRepository

    @Inject
    lateinit var userProfileRepository: UserProfileRepository

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetNestTheme {
                val onboardingCompleted by appSettingsRepository.isOnboardingCompleted.collectAsState(initial = null)
                val startupAuthState by remember {
                    cloudAuthRepository.currentUser.flatMapLatest { user ->
                        if (user == null) {
                            flowOf<StartupAuthState>(StartupAuthState.Unauthenticated)
                        } else {
                            flow<StartupAuthState> {
                                val profileResult = userProfileRepository.getProfile(user.uid)
                                if (profileResult.isSuccess) {
                                    emit(StartupAuthState.Authenticated(user, profileResult.getOrNull()))
                                } else {
                                    emit(StartupAuthState.Authenticated(user, null))
                                }
                            }
                        }
                    }
                }.collectAsState(initial = StartupAuthState.Loading)

                var initialStartDestination by remember {
                    mutableStateOf<Any?>(null)
                }

                val targetDestination = remember(onboardingCompleted, startupAuthState) {
                    StartupRouting.determineStartDestination(
                        onboardingResult = onboardingCompleted,
                        authState = startupAuthState
                    )
                }

                if (initialStartDestination == null && targetDestination != null) {
                    initialStartDestination = targetDestination
                }

                val startDestination = initialStartDestination

                if (startDestination == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    val navController = rememberNavController()
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                        enterTransition = {
                            with(NavigationAnimations) { enterFullScreenTransition() }
                        },
                        exitTransition = {
                            with(NavigationAnimations) { exitFullScreenTransition() }
                        },
                        popEnterTransition = {
                            with(NavigationAnimations) { popEnterFullScreenTransition() }
                        },
                        popExitTransition = {
                            with(NavigationAnimations) { popExitFullScreenTransition() }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                                composable<OnboardingRoute> {
                                    OnboardingScreen(
                                        onContinueToAuth = {
                                            navController.navigate(AuthRoute) {
                                                popUpTo<OnboardingRoute> { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable<AuthRoute> {
                                    AuthScreen(
                                        onAuthSuccess = {
                                            navController.navigate(DashboardRoute) {
                                                popUpTo<AuthRoute> { inclusive = true }
                                            }
                                        },
                                        onNavigateToProfileSetup = {
                                            navController.navigate(ProfileSetupRoute) {
                                                popUpTo<AuthRoute> { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable<ProfileSetupRoute> {
                                    ProfileSetupScreen(
                                        onSetupComplete = {
                                            navController.navigate(DashboardRoute) {
                                                popUpTo<ProfileSetupRoute> { inclusive = true }
                                            }
                                        },
                                        onSignOut = {
                                            navController.navigate(AuthRoute) {
                                                popUpTo<ProfileSetupRoute> { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable<DashboardRoute> {
                                    MainScreen(
                                        onSignOut = {
                                            navController.navigate(AuthRoute) {
                                                popUpTo<DashboardRoute> { inclusive = true }
                                            }
                                        },
                                        onConnectBox = {
                                            navController.navigate(ConnectBoxRoute())
                                        },
                                        onPairAnotherBox = {
                                            navController.navigate(ConnectBoxRoute(pairAnother = true))
                                        },
                                        onNavigateToChildDetail = { profileId ->
                                            navController.navigate(ChildProfileDetailRoute(profileId))
                                        },
                                        onNavigateToRouterGuide = {
                                            navController.navigate(RouterDnsGuideRoute)
                                        },
                                        onManageBoxProfile = {
                                            navController.navigate(BoxProfileRoute)
                                        },
                                        onNavigateToAccount = {
                                            navController.navigate(AccountRoute)
                                        }
                                    )
                                }
                                composable<ChildProfileDetailRoute> { backStackEntry ->
                                    val route = backStackEntry.toRoute<ChildProfileDetailRoute>()
                                    BackHandler { navController.popBackStack() }
                                    ChildProfileScreen(
                                        profileId = route.profileId,
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToConnectBox = { navController.navigate(ConnectBoxRoute()) },
                                        onNavigateToPairKidsApp = { profileId, childName ->
                                            navController.navigate(PairKidsAppRoute(profileId = profileId, childName = childName))
                                        }
                                    )
                                }
                                composable<PairKidsAppRoute> { backStackEntry ->
                                    val route = backStackEntry.toRoute<PairKidsAppRoute>()
                                    BackHandler { navController.popBackStack() }
                                    PairKidsAppScreen(
                                        profileId = route.profileId,
                                        childName = route.childName,
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<BoxProfileRoute> {
                                    BackHandler { navController.popBackStack() }
                                    BoxProfileScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToRouterGuide = { navController.navigate(RouterDnsGuideRoute) },
                                        onNavigateToConnectBox = {
                                            navController.navigate(ConnectBoxRoute()) {
                                                popUpTo<DashboardRoute> { inclusive = false }
                                            }
                                        }
                                    )
                                }
                                composable<DiagnosticsRoute> {
                                    BackHandler { navController.popBackStack() }
                                    DiagnosticsScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToRouterGuide = { navController.navigate(RouterDnsGuideRoute) },
                                        onNavigateToConnectBox = { navController.navigate(ConnectBoxRoute()) }
                                    )
                                }
                                composable<RouterDnsGuideRoute> {
                                    RouterDnsGuideScreen(
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<AccountRoute> {
                                    BackHandler { navController.popBackStack() }
                                    AccountScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToEditProfile = { navController.navigate(EditProfileRoute) },
                                        onSignOut = {
                                            navController.navigate(AuthRoute) {
                                                popUpTo<DashboardRoute> { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable<EditProfileRoute> {
                                    BackHandler { navController.popBackStack() }
                                    EditProfileScreen(
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<ConnectBoxRoute> { backStackEntry ->
                                    val route = backStackEntry.toRoute<ConnectBoxRoute>()
                                    BackHandler { navController.popBackStack() }
                                    ConnectBoxScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        pairAnother = route.pairAnother
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

