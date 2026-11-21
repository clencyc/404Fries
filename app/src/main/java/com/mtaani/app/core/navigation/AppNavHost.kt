package com.mtaani.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mtaani.app.presentation.customer.navigation.customerGraph
import com.mtaani.app.presentation.vendor.navigation.vendorGraph

@Composable
fun AppNavHost(
    sessionStatus: Flow<SessionStatus>,
) {
    val status by sessionStatus.collectAsState(
        initial = SessionStatus.Initializing,
    )
    if (status is SessionStatus.Initializing) return

    val startDestination = when (status) {
        is SessionStatus.Authenticated -> AppRoute.CustomerHome.route
        is SessionStatus.NotAuthenticated -> AppRoute.Auth.route
        else -> AppRoute.Auth.route
    }
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        authGraph(navController)
        customerGraph(navController)
        vendorGraph(navController)
    }
}


