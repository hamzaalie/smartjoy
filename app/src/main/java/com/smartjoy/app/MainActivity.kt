package com.smartjoy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartjoy.app.auth.AuthViewModel
import com.smartjoy.app.auth.ForgotPasswordScreen
import com.smartjoy.app.auth.LoginScreen
import com.smartjoy.app.auth.ProfileScreen
import com.smartjoy.app.auth.RegisterScreen
import com.smartjoy.app.auth.VerifyEmailScreen
import com.smartjoy.app.danger.DangerZoneScreen
import com.smartjoy.app.navigation.NavigationScreen
import com.smartjoy.app.tracking.ChildTrackingScreen
import com.smartjoy.app.ui.theme.SmartJoyTheme

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val VERIFY_EMAIL = "verify_email"
    const val PROFILE = "profile"
    const val NAVIGATION = "navigation"
    const val CHILD_TRACKING = "child_tracking"
    const val DANGER_ZONE = "danger_zone"

    val POST_AUTH_ROUTES = setOf(PROFILE, NAVIGATION, CHILD_TRACKING, DANGER_ZONE)
}

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartJoyTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SmartJoyNavHost(authViewModel = authViewModel)
                }
            }
        }
    }
}

@Composable
private fun SmartJoyNavHost(authViewModel: AuthViewModel) {
    val navController: NavHostController = rememberNavController()
    val uiState by authViewModel.uiState.collectAsState()

    val startDestination = when {
        uiState.isLoggedIn && uiState.isEmailVerified -> Routes.PROFILE
        uiState.isLoggedIn -> Routes.VERIFY_EMAIL
        else -> Routes.LOGIN
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                uiState = uiState,
                onLogin = { email, password -> authViewModel.login(email, password) },
                onNavigateToRegister = {
                    authViewModel.clearMessages()
                    navController.navigate(Routes.REGISTER)
                },
                onNavigateToForgotPassword = {
                    authViewModel.clearMessages()
                    navController.navigate(Routes.FORGOT_PASSWORD)
                }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                uiState = uiState,
                onRegister = { name, email, password, confirmPassword ->
                    authViewModel.register(name, email, password, confirmPassword)
                },
                onNavigateToLogin = {
                    authViewModel.clearMessages()
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                uiState = uiState,
                onSendResetEmail = { email -> authViewModel.sendPasswordReset(email) },
                onNavigateBack = {
                    authViewModel.clearMessages()
                    authViewModel.resetPasswordResetFlag()
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.VERIFY_EMAIL) {
            VerifyEmailScreen(
                uiState = uiState,
                onResendEmail = { authViewModel.resendVerificationEmail() },
                onCheckVerified = { authViewModel.refreshEmailVerified() },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) { popUpTo(0) }
                }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                uiState = uiState,
                onUpdateName = { newName -> authViewModel.updateDisplayName(newName) },
                onOpenNavigation = { navController.navigate(Routes.NAVIGATION) },
                onOpenChildTracking = { navController.navigate(Routes.CHILD_TRACKING) },
                onOpenDangerZone = { navController.navigate(Routes.DANGER_ZONE) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) { popUpTo(0) }
                }
            )
        }
        composable(Routes.NAVIGATION) {
            NavigationScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CHILD_TRACKING) {
            ChildTrackingScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.DANGER_ZONE) {
            DangerZoneScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }

    LaunchedEffect(uiState.isLoggedIn, uiState.isEmailVerified) {
        val currentRoute = navController.currentDestination?.route
        if (uiState.isLoggedIn && uiState.isEmailVerified && currentRoute !in Routes.POST_AUTH_ROUTES) {
            navController.navigate(Routes.PROFILE) { popUpTo(0) }
        } else if (
            uiState.isLoggedIn && !uiState.isEmailVerified &&
            currentRoute != Routes.VERIFY_EMAIL && currentRoute !in Routes.POST_AUTH_ROUTES
        ) {
            navController.navigate(Routes.VERIFY_EMAIL) { popUpTo(0) }
        }
    }
}
