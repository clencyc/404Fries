package com.mtaani.app.presentation.vendor.navigation

import androidx.navigation.NavType
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mtaani.app.core.navigation.AppRoute
import com.mtaani.app.presentation.vendor.shop.VendorDashboardScreen
import com.mtaani.app.presentation.vendor.shop.VendorShopSetupScreen

fun NavGraphBuilder.vendorGraph(navController: NavHostController) {
    composable(AppRoute.VendorShopSetup.route) {
        VendorShopSetupScreen(navController)
    }
    composable(
        route = AppRoute.VendorDashboard.route,
        arguments = listOf(navArgument("shopId") { type = NavType.StringType }),
    ) { backStackEntry ->
        VendorDashboardScreen(
            navController = navController,
            shopId = backStackEntry.arguments?.getString("shopId").orEmpty(),
        )
    }
}