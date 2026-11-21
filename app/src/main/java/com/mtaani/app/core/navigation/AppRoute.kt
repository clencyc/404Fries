package com.mtaani.app.core.navigation
sealed class AppRoute(val route: String) {
    data object Auth : AppRoute("auth")
    data object CustomerHome : AppRoute("customer/home")
    data object CustomerCart : AppRoute("customer/cart")
    data object CustomerOrders : AppRoute("customer/orders")
    data object CustomerProfile : AppRoute("customer/profile")
    data object CustomerShop : AppRoute("customer/shop/{shopId}") {
        fun route(shopId: String): String = "customer/shop/$shopId"
    }
    data object CustomerCheckout : AppRoute("customer/checkout")
    data object CustomerOrderTracking : AppRoute("customer/order-tracking")
    data object VendorShopSetup : AppRoute("vendor/shop-setup")
    data object VendorDashboard : AppRoute("vendor/dashboard/{shopId}") {
        fun route(shopId: String): String = "vendor/dashboard/$shopId"
    }
    data object VendorOrders : AppRoute("vendor/orders")
    data object RiderDeliveries : AppRoute("rider/deliveries")
}
