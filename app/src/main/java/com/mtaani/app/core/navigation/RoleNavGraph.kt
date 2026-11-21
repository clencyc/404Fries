package com.mtaani.app.core.navigation

import androidx.navigation.NavType
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.navArgument
import com.mtaani.app.presentation.auth.onboarding.WelcomeScreen
import com.mtaani.app.presentation.auth.onboarding.EmailAuthScreen
import com.mtaani.app.presentation.auth.onboarding.LocationScreen
import com.mtaani.app.presentation.auth.onboarding.OtpScreen
import com.mtaani.app.presentation.auth.onboarding.PhoneAuthScreen

object AuthRoute {
    const val Root = "auth"
    const val Welcome = "auth/welcome"
    const val Login = "auth/login"
    const val Phone = "auth/phone"
    const val Email = "auth/email"
    const val Otp = "auth/otp/{phone}"
    const val Location = "auth/location"

    fun otp(phone: String): String = "auth/otp/${android.net.Uri.encode(phone)}"
}

fun NavGraphBuilder.authGraph(navController: NavHostController) {
    navigation(
        route = AuthRoute.Root,
        startDestination = AuthRoute.Welcome,
    ) {
        composable(AuthRoute.Welcome) {
            WelcomeScreen(navController)
        }

        composable(AuthRoute.Email) {
            EmailAuthScreen(navController)
        }

        composable(AuthRoute.Phone) {
            PhoneAuthScreen(navController)
        }

        composable(
            route = AuthRoute.Otp,
            arguments = listOf(navArgument("phone") { type = NavType.StringType }),
        ) { backStackEntry ->
            OtpScreen(
                navController = navController,
                phone = backStackEntry.arguments?.getString("phone").orEmpty(),
            )
        }

        composable(AuthRoute.Location) {
            LocationScreen(navController)
        }
    }
}
