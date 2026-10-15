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
import androidx.compose.runtime.Composable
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
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import com.vibedevs3.netnest.feature.auth.navigation.ProfileSetupRoute
import com.vibedevs3.netnest.feature.auth.ui.AuthScreen
import com.vibedevs3.netnest.feature.auth.ui.OnboardingScreen
import com.vibedevs3.netnest.feature.auth.ui.ProfileSetupScreen
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import com.vibedevs3.netnest.feature.dashboard.ui.DashboardScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import javax.inject.Inject

sealed interface StartupAuthState {
    data object Loading : StartupAuthState
    data class Authenticated(val user: CloudUser) : StartupAuthState
    data object Unauthenticated : StartupAuthState
}

object StartupRouting {
    fun determineStartDestination(
        onboardingResult: Result<Boolean>?,
        authState: StartupAuthState
    ): Any? {
        if (onboardingResult == null || onboardingResult.isFailure || authState is StartupAuthState.Loading) {
            return null
        }
        val isOnboardingCompleted = onboardingResult.getOrNull() == true
        if (!isOnboardingCompleted) return OnboardingRoute
        return when (authState) {
            is StartupAuthState.Authenticated -> {
                if (!authState.user.isEmailVerified && authState.user.provider == "password") {
                    AuthRoute
                } else if (authState.user.provider == "password" && authState.user.displayName.isNullOrBlank()) {
                    ProfileSetupRoute
                } else {
                    DashboardRoute
                }
            }
            is StartupAuthState.Unauthenticated -> AuthRoute
            StartupAuthState.Loading -> null
        }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appSettingsRepository: AppSettingsRepository

    @Inject
    lateinit var cloudAuthRepository: CloudAuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetNestTheme {
                val onboardingResult by appSettingsRepository.isOnboardingCompleted.collectAsState(initial = null)
                val authState by remember(cloudAuthRepository) {
                    cloudAuthRepository.currentUser.map { user ->
                        if (user != null) StartupAuthState.Authenticated(user) else StartupAuthState.Unauthenticated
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
                    onboardingResult?.isFailure == true -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.error_loading_settings_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.error_loading_settings_desc),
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
                                        }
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