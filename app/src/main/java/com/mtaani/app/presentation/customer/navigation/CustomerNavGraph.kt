package com.mtaani.app.presentation.customer.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mtaani.app.core.navigation.AppRoute
import com.mtaani.app.presentation.customer.CustomerCartScreen
import com.mtaani.app.presentation.customer.CustomerCheckoutScreen
import com.mtaani.app.presentation.customer.CustomerHomeScreen
import com.mtaani.app.presentation.customer.CustomerOrdersScreen
import com.mtaani.app.presentation.customer.CustomerOrderTrackingScreen
import com.mtaani.app.presentation.customer.CustomerProfileScreen
import com.mtaani.app.presentation.customer.CustomerShopScreen

fun NavGraphBuilder.customerGraph(navController: NavHostController) {
    composable(AppRoute.CustomerHome.route) {
        CustomerHomeScreen(navController)
    }
    composable(
        route = AppRoute.CustomerShop.route,
        arguments = listOf(navArgument("shopId") { type = NavType.StringType }),
    ) { backStackEntry ->
        CustomerShopScreen(
            navController,
            shopId = backStackEntry.arguments?.getString("shopId").orEmpty(),
        )
    }
    composable(AppRoute.CustomerCart.route) {
        CustomerCartScreen(navController)
    }
    composable(AppRoute.CustomerCheckout.route) {
        CustomerCheckoutScreen(navController)
    }
    composable(AppRoute.CustomerOrderTracking.route) {
        CustomerOrderTrackingScreen(navController)
    }
    composable(AppRoute.CustomerOrders.route) {
        CustomerOrdersScreen(navController)
    }
    composable(AppRoute.CustomerProfile.route) {
        CustomerProfileScreen(navController)
    }
}