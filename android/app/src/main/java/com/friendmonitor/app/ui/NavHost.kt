package com.friendmonitor.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.friendmonitor.app.data.Repository
import com.friendmonitor.app.ui.auth.LoginScreen
import com.friendmonitor.app.ui.auth.RegisterScreen
import com.friendmonitor.app.ui.dashboard.DashboardScreen
import com.friendmonitor.app.ui.onboarding.ConsentScreen
import com.friendmonitor.app.ui.pairing.PairingScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONSENT = "consent"
    const val PAIRING = "pairing"
    const val DASHBOARD = "dashboard"
}

@Composable
fun AppNavHost(
    repository: Repository,
    isLoggedIn: Boolean,
    consentGiven: Boolean,
    onConsentGiven: () -> Unit,
) {
    val navController = rememberNavController()
    var initialRoute by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(isLoggedIn, consentGiven) {
        if (!isLoggedIn) {
            initialRoute = Routes.LOGIN
            return@LaunchedEffect
        }
        if (!consentGiven) {
            initialRoute = Routes.CONSENT
            return@LaunchedEffect
        }
        repository.pairStatus()
            .onSuccess { status ->
                initialRoute = if (status.status == "active") Routes.DASHBOARD else Routes.PAIRING
            }
            .onFailure {
                initialRoute = Routes.PAIRING
            }
    }

    if (initialRoute == null) return

    val startDestination = initialRoute!!

    androidx.compose.runtime.key(isLoggedIn, consentGiven, startDestination) {
        NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                repository = repository,
                onNavigateRegister = { navController.navigate(Routes.REGISTER) },
                onLoginSuccess = {
                    navController.navigate(Routes.CONSENT) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                repository = repository,
                onNavigateLogin = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(Routes.CONSENT) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.CONSENT) {
            ConsentScreen(
                onAccept = {
                    onConsentGiven()
                    navController.navigate(Routes.PAIRING) {
                        popUpTo(Routes.CONSENT) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.PAIRING) {
            PairingScreen(
                repository = repository,
                onPaired = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.PAIRING) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(repository = repository)
        }
        }
    }
}
