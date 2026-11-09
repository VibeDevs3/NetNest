package com.vibedevs3.netnest

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.remember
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
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import com.vibedevs3.netnest.feature.dashboard.ui.DashboardScreen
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
                val onboardingResult by appSettingsRepository.isOnboardingCompleted.collectAsState(initial = null)
                val authState by remember(cloudAuthRepository, userProfileRepository) {
                    cloudAuthRepository.currentUser.flatMapLatest { user ->
                        flow {
                            if (user == null) {
                                emit(StartupAuthState.Unauthenticated)
                            } else if (!user.isEmailVerified && user.provider == "password") {
                                emit(StartupAuthState.Authenticated(user, profile = null))
                            } else {
                                emit(StartupAuthState.Loading)
                                val profileResult = userProfileRepository.getProfile(user.uid)
                                if (profileResult.isSuccess) {
                                    emit(StartupAuthState.Authenticated(user, profile = profileResult.getOrNull()))
                                } else {
                                    emit(StartupAuthState.Error(profileResult.exceptionOrNull()?.message))
                                }
                            }
                        }
                    }
                }.collectAsState(initial = StartupAuthState.Loading)

                when {
                    onboardingResult == null || authState is StartupAuthState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    onboardingResult?.isFailure == true || authState is StartupAuthState.Error -> {
                        val isProfileError = authState is StartupAuthState.Error
                        val errorTitle = if (isProfileError) {
                            stringResource(R.string.error_loading_profile_title)
                        } else {
                            stringResource(R.string.error_loading_settings_title)
                        }
                        val errorDesc = if (isProfileError) {
                            stringResource(R.string.error_loading_profile_desc)
                        } else {
                            stringResource(R.string.error_loading_settings_desc)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = errorTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errorDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = { recreate() }) {
                                    Text(text = stringResource(R.string.retry_button))
                                }
                            }
                        }
                    }
                    else -> {
                        val startDestination: Any = StartupRouting.determineStartDestination(
                            onboardingResult = onboardingResult,
                            authState = authState
                        ) ?: AuthRoute

                        val navController = rememberNavController()
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            contentWindowInsets = WindowInsets(0, 0, 0, 0)
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = startDestination,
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
                                    DashboardScreen(
                                        onSignOut = {
                                            navController.navigate(AuthRoute) {
                                                popUpTo<DashboardRoute> { inclusive = true }
                                            }
                                        },
                                        onConnectBox = {
                                            navController.navigate(ConnectBoxRoute)
                                        },
                                        devicesTabContent = {
                                            DevicesScreen(
                                                onNavigateToConnectBox = {
                                                    navController.navigate(ConnectBoxRoute)
                                                }
                                            )
                                        },
                                        childrenTabContent = {
                                            ChildrenScreen(
                                                onNavigateToConnectBox = {
                                                    navController.navigate(ConnectBoxRoute)
                                                },
                                                onNavigateToChildDetail = { profileId ->
                                                    navController.navigate(ChildProfileDetailRoute(profileId))
                                                }
                                            )
                                        },
                                        activityTabContent = {
                                            ActivityScreen(
                                                onNavigateToConnectBox = {
                                                    navController.navigate(ConnectBoxRoute)
                                                }
                                            )
                                        },
                                        onNavigateToChildDetail = { profileId ->
                                            navController.navigate(ChildProfileDetailRoute(profileId))
                                        },
                                        onNavigateToDiagnostics = {
                                            navController.navigate(DiagnosticsRoute)
                                        },
                                        onNavigateToRouterGuide = {
                                            navController.navigate(RouterDnsGuideRoute)
                                        },
                                        onManageBoxProfile = {
                                            navController.navigate(BoxProfileRoute)
                                        },
                                        onNavigateToAccount = {
                                            navController.navigate(AccountRoute)
                                        },
                                        moreTabContent = {
                                            MoreScreen(
                                                onNavigateToRouterGuide = {
                                                    navController.navigate(RouterDnsGuideRoute)
                                                },
                                                onNavigateToAccount = {
                                                    navController.navigate(AccountRoute)
                                                },
                                                onSignOut = {
                                                    navController.navigate(AuthRoute) {
                                                        popUpTo<DashboardRoute> { inclusive = true }
                                                    }
                                                }
                                            )
                                        }
                                    )
                                }
                                composable<ChildProfileDetailRoute> { backStackEntry ->
                                    val route = backStackEntry.toRoute<ChildProfileDetailRoute>()
                                    ChildProfileScreen(
                                        profileId = route.profileId,
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToConnectBox = { navController.navigate(ConnectBoxRoute) },
                                        onNavigateToPairKidsApp = { profileId, childName ->
                                            navController.navigate(PairKidsAppRoute(profileId = profileId, childName = childName))
                                        }
                                    )
                                }
                                composable<PairKidsAppRoute> { backStackEntry ->
                                    val route = backStackEntry.toRoute<PairKidsAppRoute>()
                                    PairKidsAppScreen(
                                        profileId = route.profileId,
                                        childName = route.childName,
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<BoxProfileRoute> {
                                    BoxProfileScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToDiagnostics = { navController.navigate(DiagnosticsRoute) },
                                        onNavigateToRouterGuide = { navController.navigate(RouterDnsGuideRoute) },
                                        onNavigateToConnectBox = {
                                            navController.navigate(ConnectBoxRoute) {
                                                popUpTo<DashboardRoute> { inclusive = false }
                                            }
                                        }
                                    )
                                }
                                composable<DiagnosticsRoute> {
                                    DiagnosticsScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToRouterGuide = { navController.navigate(RouterDnsGuideRoute) },
                                        onNavigateToConnectBox = { navController.navigate(ConnectBoxRoute) }
                                    )
                                }
                                composable<RouterDnsGuideRoute> {
                                    RouterDnsGuideScreen(
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<AccountRoute> {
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
                                    EditProfileScreen(
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<ConnectBoxRoute> {
                                    ConnectBoxScreen(
                                        onNavigateBack = { navController.popBackStack() }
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