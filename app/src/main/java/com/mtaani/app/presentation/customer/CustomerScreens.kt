package com.mtaani.app.presentation.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mtaani.app.core.navigation.AppRoute
import com.mtaani.app.core.navigation.AuthRoute
import com.revenuecat.purchases.Purchases
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

private val Screen = Color(0xFFFBF9F3)
private val Ink = Color(0xFF141414)
private val Muted = Color(0xFF6B6B66)
private val Border = Color(0xFFD8D5CD)
private val Accent = Color(0xFFC2410C)

private data class ShopOption(
    val id: String,
    val name: String,
    val description: String,
    val openLabel: String,
    val deliveryFee: Int,
)

@Serializable
private data class CustomerShopRecord(
    val id: String,
    val name: String,
    val category: String = "Other",
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("location_label") val locationLabel: String? = null,
    @SerialName("delivery_fee") val deliveryFee: Int = 50,
    @SerialName("opens_at") val opensAt: String = "07:00",
    @SerialName("closes_at") val closesAt: String = "21:00",
)

private fun CustomerShopRecord.toShopOption() = ShopOption(
    id = id,
    name = name,
    description = listOfNotNull(category, locationLabel).joinToString(" · "),
    openLabel = if (isActive) "Open · closes $closesAt" else "Closed · opens $opensAt",
    deliveryFee = deliveryFee,
)

@Serializable
private data class SubscriptionRecord(
    @SerialName("shop_id") val shopId: String,
)

@Serializable
private data class SubscriptionInsert(
    @SerialName("shop_id") val shopId: String,
)

private data class MenuItem(
    val name: String,
    val description: String,
    val price: Int,
    val category: String,
)

private data class CartLine(
    val item: MenuItem,
    val quantity: Int = 1,
    val size: String = "Regular",
    val extras: List<String> = emptyList(),
    val extraCost: Int = 0,
) {
    val total: Int get() = (item.price + extraCost) * quantity
}

private data class DemoOrder(
    val number: String,
    val shopName: String,
    val lines: List<CartLine>,
    val deliveryFee: Int,
    val statusStep: Int = 1,
) {
    val itemsTotal: Int get() = lines.sumOf { it.total }
    val total: Int get() = itemsTotal + deliveryFee
}

private val MenuItems = listOf(
    MenuItem("Plain chips", "Hand-cut and lightly salted.", 100, "Fries"),
    MenuItem("Chips masala", "Tossed in spiced masala.", 130, "Fries"),
    MenuItem("Chips and sausage", "A full portion with a grilled sausage.", 160, "Fries"),
    MenuItem("Smokie", "A classic grilled smokie.", 60, "Sausage"),
    MenuItem("Beef samosa", "Crispy pastry with a savoury filling.", 50, "Samosa"),
    MenuItem("Grilled chicken", "Seasoned and grilled chicken.", 250, "Chicken"),
    MenuItem("Fresh juice", "Freshly blended seasonal fruit.", 120, "Juice"),
)

private object DemoCart {
    val lines = mutableStateListOf<CartLine>()

    fun add(line: CartLine) {
        val index = lines.indexOfFirst {
            it.item == line.item && it.size == line.size && it.extras == line.extras
        }
        if (index >= 0) {
            lines[index] = lines[index].copy(quantity = lines[index].quantity + line.quantity)
        } else {
            lines.add(line)
        }
    }

    fun remove(index: Int) {
        lines.removeAt(index)
    }

    fun increase(index: Int) {
        val line = lines[index]
        lines[index] = line.copy(quantity = line.quantity + 1)
    }

    fun decrease(index: Int) {
        val line = lines[index]
        if (line.quantity == 1) {
            remove(index)
        } else {
            lines[index] = line.copy(quantity = line.quantity - 1)
        }
    }

    fun clear() = lines.clear()
}

private object DemoOrderState {
    var current by mutableStateOf<DemoOrder?>(null)
        private set
    private var nextNumber = 214

    fun create(lines: List<CartLine>, deliveryFee: Int) {
        current = DemoOrder(
            number = nextNumber++.toString().padStart(4, '0'),
            shopName = "Juja Fries Corner",
            lines = lines.toList(),
            deliveryFee = deliveryFee,
        )
    }

    fun advanceStatus() {
        current = current?.let { order ->
            order.copy(statusStep = (order.statusStep + 1).coerceAtMost(3))
        }
    }
}

private object DemoSubscriptions {
    val shopIds = mutableStateListOf<String>()
    var customerId by mutableStateOf<String?>(null)

    fun replace(customerId: String, ids: List<String>) {
        this.customerId = customerId
        shopIds.clear()
        shopIds.addAll(ids)
    }
}

@Composable
fun CustomerHomeScreen(navController: NavHostController) {
    var query by remember { mutableStateOf("") }
    val subscribedShopIds = DemoSubscriptions.shopIds
    val supabase: SupabaseClient = koinInject()
    val scope = rememberCoroutineScope()
    var subscriptionError by remember { mutableStateOf<String?>(null) }
    var pendingShopIds by remember { mutableStateOf(emptySet<String>()) }
    var shops by remember { mutableStateOf<List<ShopOption>>(emptyList()) }

    LaunchedEffect(supabase) {
        try {
            shops = supabase.from("shops").select()
                .decodeList<CustomerShopRecord>()
                .map(CustomerShopRecord::toShopOption)
            val user = supabase.auth.retrieveUserForCurrentSession()
            val subscriptions = supabase.from("subscriptions").select {
                filter { eq("customer_id", user.id) }
            }.decodeList<SubscriptionRecord>()
            DemoSubscriptions.replace(user.id, subscriptions.map { it.shopId })
        } catch (exception: Exception) {
            subscriptionError = exception.message ?: "Could not load your shops"
        }
    }

    fun toggleSubscription(shop: ShopOption) {
        if (shop.id in pendingShopIds) return
        val customerId = DemoSubscriptions.customerId
        if (customerId == null) {
            subscriptionError = "Your account session is unavailable. Sign in again."
            return
        }

        val wasSubscribed = shop.id in subscribedShopIds
        pendingShopIds = pendingShopIds + shop.id
        scope.launch {
            try {
                updateShopSubscription(supabase, customerId, shop.id, wasSubscribed)
                if (wasSubscribed) subscribedShopIds.remove(shop.id)
                else subscribedShopIds.add(shop.id)
                subscriptionError = null
            } catch (exception: Exception) {
                subscriptionError = exception.message ?: "Could not update your shops"
            } finally {
                pendingShopIds = pendingShopIds - shop.id
            }
        }
    }

    CustomerShell(navController, selected = AppRoute.CustomerHome.route) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text("Delivering to", color = Muted, style = MaterialTheme.typography.bodyLarge)
            Text(
                "Juja, Kiambu  ⌄",
                color = Ink,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(20.dp))
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search shops and food",
            )
            Spacer(Modifier.height(30.dp))
            Text("YOUR SHOPS", color = Muted, style = MaterialTheme.typography.titleMedium)
            subscriptionError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Accent, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            val subscribedShops = shops.filter { it.id in subscribedShopIds }
            if (subscribedShops.isEmpty()) {
                Text(
                    "Subscribe to the shops you order from often. They'll show up here.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                subscribedShops.forEach { shop ->
                    ShopRow(
                        name = shop.name,
                        description = shop.description,
                        openLabel = shop.openLabel,
                        subscribed = true,
                        onSubscribe = { toggleSubscription(shop) },
                        onClick = {
                            navController.navigate(AppRoute.CustomerShop.route(shop.id))
                        },
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("NEAR YOU", color = Muted, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            shops.filter { it.name.contains(query, ignoreCase = true) }.forEach { shop ->
                ShopRow(
                    name = shop.name,
                    description = shop.description,
                    openLabel = shop.openLabel,
                    subscribed = shop.id in subscribedShopIds,
                    onSubscribe = { toggleSubscription(shop) },
                    onClick = {
                        navController.navigate(AppRoute.CustomerShop.route(shop.id))
                    },
                )
            }
        }
    }
}

@Composable
fun CustomerShopScreen(navController: NavHostController, shopId: String) {
    var category by remember { mutableStateOf("Fries") }
    var selectedItem by remember { mutableStateOf<MenuItem?>(null) }
    val supabase: SupabaseClient = koinInject()
    val scope = rememberCoroutineScope()
    var subscriptionError by remember { mutableStateOf<String?>(null) }
    var isUpdatingSubscription by remember { mutableStateOf(false) }
    var shop by remember { mutableStateOf<ShopOption?>(null) }
    var shopError by remember { mutableStateOf<String?>(null) }
    val subscribed = shop?.id in DemoSubscriptions.shopIds
    val categories = listOf("Fries", "Sausage", "Samosa", "Chicken", "Juice")

    LaunchedEffect(supabase, shopId) {
        try {
            shop = supabase.from("shops").select {
                filter { eq("id", shopId) }
            }.decodeList<CustomerShopRecord>().firstOrNull()?.toShopOption()
            if (shop == null) shopError = "This shop is unavailable."
        } catch (exception: Exception) {
            shopError = exception.message ?: "Could not load this shop"
        }
    }

    CustomerShell(navController, selected = AppRoute.CustomerHome.route) {
        if (shop == null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                BackLabel(onClick = { navController.popBackStack() })
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(shopError ?: "Loading shop…", color = shopError?.let { Accent } ?: Muted)
                }
            }
        } else {
            val currentShop = shop!!
            Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                BackLabel(onClick = { navController.popBackStack() })
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            currentShop.name,
                            color = Ink,
                            style = MaterialTheme.typography.displaySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${currentShop.openLabel} · Delivery KES ${currentShop.deliveryFee}",
                            color = Muted,
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    PillButton(
                        text = if (subscribed) "Subscribed" else "Subscribe",
                        selected = subscribed,
                        onClick = {
                            if (!isUpdatingSubscription) {
                                isUpdatingSubscription = true
                                scope.launch {
                                    try {
                                        val customerId = DemoSubscriptions.customerId
                                            ?: supabase.auth.retrieveUserForCurrentSession().id
                                        updateShopSubscription(
                                            supabase,
                                            customerId,
                                            currentShop.id,
                                            subscribed,
                                        )
                                        if (subscribed) DemoSubscriptions.shopIds.remove(currentShop.id)
                                        else DemoSubscriptions.shopIds.add(currentShop.id)
                                        DemoSubscriptions.customerId = customerId
                                        subscriptionError = null
                                    } catch (exception: Exception) {
                                        subscriptionError = exception.message
                                            ?: "Could not update your shops"
                                    } finally {
                                        isUpdatingSubscription = false
                                    }
                                }
                            }
                        },
                    )
                }
                subscriptionError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = Accent, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    categories.forEach {
                        Column(
                            modifier = Modifier.clickable { category = it },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                it,
                                color = if (category == it) Ink else Muted,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.height(8.dp))
                            Box(
                                Modifier
                                    .widthLine(if (category == it) 44.dp else 0.dp)
                                    .height(2.dp)
                                    .background(Ink),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                MenuItems.filter { it.category == category }.forEach { item ->
                    MenuItemRow(item = item, onAdd = { selectedItem = item })
                }
            }
        }
        }
    }

    selectedItem?.let { item ->
        ItemOptionsSheet(
            item = item,
            onDismiss = { selectedItem = null },
            onAdd = { line ->
                DemoCart.add(line)
                selectedItem = null
            },
        )
    }
}

@Composable
fun CustomerCartScreen(navController: NavHostController) {
    CustomerShell(navController, selected = AppRoute.CustomerCart.route) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            BackLabel(onClick = { navController.popBackStack() })
            Text("Your cart", color = Ink, style = MaterialTheme.typography.displaySmall)
            Text("Juja Fries Corner", color = Muted, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
            if (DemoCart.lines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Nothing here yet.", color = Muted, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(20.dp))
                        OutlineAction("Browse the menu") {
                            navController.navigate(AppRoute.CustomerHome.route)
                        }
                    }
                }
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    DemoCart.lines.forEachIndexed { index, line ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(line.item.name, color = Ink, style = MaterialTheme.typography.titleLarge)
                                Text("${line.size}${if (line.extras.isEmpty()) "" else " · ${line.extras.joinToString()}"}", color = Muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("KES ${line.total}", color = Ink, style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(8.dp))
                                CartQuantityControl(
                                    quantity = line.quantity,
                                    onDecrease = { DemoCart.decrease(index) },
                                    onIncrease = { DemoCart.increase(index) },
                                )
                            }
                        }
                        DividerLine()
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Subtotal  ·  KES ${DemoCart.lines.sumOf { it.total }}",
                        color = Ink,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PrimaryAction("Checkout") {
                    navController.navigate(AppRoute.CustomerCheckout.route)
                }
            }
        }
    }
}

@Composable
fun CustomerCheckoutScreen(navController: NavHostController) {
    var payment by remember { mutableStateOf("M-Pesa") }
    var notice by remember { mutableStateOf<String?>(null) }
    val subtotal = DemoCart.lines.sumOf { it.total }
    val total = subtotal + if (subtotal == 0) 0 else 50

    CustomerShell(navController, selected = null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            BackLabel(onClick = { navController.popBackStack() })
            Text("Checkout", color = Ink, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(24.dp))
            DividerLine()
            Text("Deliver to", color = Muted, modifier = Modifier.padding(top = 16.dp))
            Text("Home · Juja, Kiambu", color = Ink, style = MaterialTheme.typography.titleLarge)
            Text("No delivery notes", color = Muted)
            Spacer(Modifier.height(16.dp))
            DividerLine()
            Text("Phone", color = Muted, modifier = Modifier.padding(top = 16.dp))
            Text("+254 712 345 678", color = Ink, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            DividerLine()
            Text("Pay with", color = Muted, modifier = Modifier.padding(top = 16.dp, bottom = 10.dp))
            listOf("M-Pesa", "Card").forEach { option ->
                PaymentOption(option, selected = payment == option) { payment = option }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("Items  ·  KES $subtotal", color = Muted)
            Text("Delivery  ·  KES ${if (subtotal == 0) 0 else 50}", color = Muted)
            Text("Total  ·  KES $total", color = Ink, style = MaterialTheme.typography.titleLarge)
            Text(
                "Demo only — payment is not connected and you will not be charged.",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
            )
            notice?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Accent, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.weight(1f))
            PrimaryAction("Preview order tracking") {
                if (DemoCart.lines.isEmpty()) {
                    notice = "Add an item before continuing."
                } else {
                    DemoOrderState.create(
                        lines = DemoCart.lines.toList(),
                        deliveryFee = 50,
                    )
                    DemoCart.clear()
                    navController.navigate(AppRoute.CustomerOrderTracking.route) {
                        popUpTo(AppRoute.CustomerCheckout.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrderTrackingScreen(navController: NavHostController) {
    val order = DemoOrderState.current
    val context = LocalContext.current

    CustomerShell(navController, selected = AppRoute.CustomerOrders.route) {
        if (order == null) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("No order to track yet.", color = Muted, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(20.dp))
                OutlineAction("Browse shops") {
                    navController.navigate(AppRoute.CustomerHome.route) {
                        popUpTo(AppRoute.CustomerHome.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }
        } else {
            val statusTitle = when (order.statusStep) {
                0 -> "Order received"
                1 -> "Preparing your order"
                2 -> "Your order is on the way"
                else -> "Delivered"
            }
            val arrivalText = when (order.statusStep) {
                0, 1 -> "Arriving in about 25 min"
                2 -> "Your rider is heading to you"
                else -> "Enjoy your meal."
            }

            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        "Order ${order.number} · ${order.shopName}",
                        color = Muted,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(statusTitle, color = Ink, style = MaterialTheme.typography.displaySmall)
                    Text(arrivalText, color = Muted, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(30.dp))

                    OrderProgress(order.statusStep)

                    Spacer(Modifier.height(28.dp))
                    DividerLine()
                    Spacer(Modifier.height(12.dp))
                    order.lines.forEach { line ->
                        val options = buildList {
                            add(line.size)
                            addAll(line.extras)
                        }.joinToString()
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                "${line.quantity} × ${line.item.name} ($options)",
                                modifier = Modifier.weight(1f),
                                color = Ink,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                "KES ${line.total}",
                                color = Muted,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Delivery", color = Ink, style = MaterialTheme.typography.bodyLarge)
                        Text("KES ${order.deliveryFee}", color = Muted, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Order total · demo", color = Ink, style = MaterialTheme.typography.titleLarge)
                        Text("KES ${order.total}", color = Ink, style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "Payment has not been processed.",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (order.statusStep < 3) {
                        Text(
                            "Advance status (demo)",
                            modifier = Modifier
                                .clickable { DemoOrderState.advanceStatus() }
                                .padding(vertical = 18.dp),
                            color = Muted,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Shop contact details are not available yet.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier.weight(1f).height(64.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.5.dp, Ink),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
                    ) {
                        Text("☎  Call shop", style = MaterialTheme.typography.titleLarge)
                    }
                    Button(
                        onClick = {
                            navController.navigate(AppRoute.CustomerHome.route) {
                                popUpTo(AppRoute.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier.weight(1f).height(64.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                    ) {
                        Text("Back to shops", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrdersScreen(navController: NavHostController) {
    var tab by remember { mutableStateOf("Active") }
    val order = DemoOrderState.current
    val visibleOrder = order?.takeIf {
        if (tab == "Active") it.statusStep < 3 else it.statusStep == 3
    }

    CustomerShell(navController, selected = AppRoute.CustomerOrders.route) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
            Text("Orders", color = Ink, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFF0EEE7))
                    .padding(4.dp),
            ) {
                listOf("Active", "Past").forEach { label ->
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (tab == label) Color.White else Color.Transparent)
                            .clickable { tab = label }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (tab == label) Ink else Muted, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (visibleOrder != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                            .clickable {
                                navController.navigate(AppRoute.CustomerOrderTracking.route) {
                                    launchSingleTop = true
                                }
                            }
                            .padding(20.dp),
                    ) {
                        Text(
                            "Order ${visibleOrder.number} · ${visibleOrder.shopName}",
                            color = Ink,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            when (visibleOrder.statusStep) {
                                0 -> "Order received"
                                1 -> "Preparing your order"
                                2 -> "Your order is on the way"
                                else -> "Delivered"
                            },
                            color = Muted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("KES ${visibleOrder.total}", color = Ink)
                        Text("View order  ›", color = Accent, modifier = Modifier.padding(top = 12.dp))
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (tab == "Active") "No active orders. Your next order will show up here."
                            else "No past orders yet.",
                            color = Muted,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(24.dp))
                        OutlineAction("Browse shops") {
                            navController.navigate(AppRoute.CustomerHome.route) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderProgress(statusStep: Int) {
    val steps = listOf(
        "Order received" to "The shop has your order.",
        "Preparing" to "Being made fresh.",
        "On the way" to "A rider is heading to you.",
        "Delivered" to "Enjoy.",
    )

    steps.forEachIndexed { index, (title, description) ->
        val complete = index < statusStep
        val active = index == statusStep
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.width(42.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = if (complete) Ink else Screen,
                    border = if (complete) null else BorderStroke(
                        3.dp,
                        if (active) Accent else Border,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (complete) {
                            Text("✓", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                if (index < steps.lastIndex) {
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .width(2.dp)
                            .height(42.dp)
                            .background(if (index < statusStep) Ink else Border),
                    )
                }
            }
            Column(Modifier.padding(start = 16.dp, top = 2.dp, bottom = 22.dp)) {
                Text(
                    title,
                    color = if (index < statusStep || active) Ink else Muted,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(description, color = Muted, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun CustomerProfileScreen(navController: NavHostController) {
    val supabase: SupabaseClient = koinInject()
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("Loading…") }
    var phone by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var savedAddress by remember { mutableStateOf("Home · Juja, Kiambu\nNo delivery notes") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val user = supabase.auth.retrieveUserForCurrentSession()
            email = user.email.orEmpty().ifBlank { "Email not added" }
            phone = user.phone.orEmpty()
            name = user.userMetadata?.get("name")?.toString().orEmpty()
                .ifBlank { email.substringBefore("@").ifBlank { "Mtaani customer" } }
        } catch (exception: Exception) {
            email = "Account details unavailable"
            error = exception.message ?: "Could not load profile"
        }
    }

    CustomerShell(navController, selected = AppRoute.CustomerProfile.route) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text("Profile", color = Ink, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(Ink),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(email.firstOrNull()?.uppercase() ?: "U", color = Color.White, style = MaterialTheme.typography.headlineLarge)
                }
                Column(Modifier.padding(start = 16.dp)) {
                    Text(email, color = Ink, style = MaterialTheme.typography.titleLarge)
                    Text(phone, color = Muted)
                }
            }
            error?.let { Text(it, color = Accent, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(24.dp))
            ProfileValue("Name", name.ifBlank { "Add your name" })
            ProfileValue("Email", email)
            ProfileValue("Phone", phone.ifBlank { "Not available" })
            ProfileValue("Saved address", savedAddress)
            ProfileValue("Subscribed shops", "None yet")
            RevenueCatSubscriptionSection()
            DividerLine()
            OutlineAction("Set up your shop", modifier = Modifier.fillMaxWidth()) {
                navController.navigate(AppRoute.VendorShopSetup.route)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clickable { }.padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Help and support", color = Ink, style = MaterialTheme.typography.titleLarge)
                Text("›", color = Muted, style = MaterialTheme.typography.headlineSmall)
            }
            DividerLine()
            Spacer(Modifier.height(18.dp))
            OutlineAction("Log out", modifier = Modifier.fillMaxWidth()) {
                scope.launch {
                    try {
                        supabase.auth.signOut()
                        if (!Purchases.sharedInstance.isAnonymous) {
                            Purchases.sharedInstance.logOut()
                        }
                        navController.navigate(AuthRoute.Root) {
                            launchSingleTop = true
                        }
                    } catch (exception: Exception) {
                        error = exception.message ?: "Could not sign out"
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerShell(
    navController: NavHostController,
    selected: String?,
    content: @Composable () -> Unit,
) {
    Scaffold(
        containerColor = Screen,
        bottomBar = {
            NavigationBar(
                containerColor = Screen,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                val items = listOf(
                    Triple("Home", "⌂", AppRoute.CustomerHome.route),
                    Triple("Cart", "", AppRoute.CustomerCart.route),
                    Triple("Orders", "▤", AppRoute.CustomerOrders.route),
                    Triple("Profile", "○", AppRoute.CustomerProfile.route),
                )
                val cartItemCount = DemoCart.lines.sumOf { it.quantity }
                items.forEach { (label, icon, route) ->
                    NavigationBarItem(
                        selected = selected == route,
                        onClick = {
                            if (selected != route) {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        },
                        icon = {
                            if (route == AppRoute.CustomerCart.route) {
                                BadgedBox(
                                    badge = {
                                        if (cartItemCount > 0) {
                                            Badge {
                                                Text(
                                                    if (cartItemCount > 99) "99+" else cartItemCount.toString(),
                                                )
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingCart,
                                        contentDescription = "Cart",
                                    )
                                }
                            } else {
                                Text(icon, style = MaterialTheme.typography.headlineSmall)
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            content()
        }
    }
}

private suspend fun updateShopSubscription(
    supabase: SupabaseClient,
    customerId: String,
    shopId: String,
    isSubscribed: Boolean,
) {
    if (isSubscribed) {
        supabase.from("subscriptions").delete {
            filter {
                eq("customer_id", customerId)
                eq("shop_id", shopId)
            }
        }
    } else {
        supabase.from("subscriptions").insert(SubscriptionInsert(shopId))
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = Muted) },
        leadingIcon = { Text("⌕", color = Muted, style = MaterialTheme.typography.headlineSmall) },
        singleLine = true,
        shape = RoundedCornerShape(22.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color(0xFFF0EEE7),
            unfocusedContainerColor = Color(0xFFF0EEE7),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun ShopRow(
    name: String,
    description: String,
    openLabel: String,
    subscribed: Boolean,
    onSubscribe: () -> Unit,
    onClick: () -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = when (name) {
                "Juja Fries Corner" -> Color(0xFFF2E8D5)
                "Sunrise Bakery" -> Color(0xFFEDE9DD)
                else -> Color(0xFFE1EADB)
            }
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(tint), contentAlignment = Alignment.Center) {
                Text(name.first().toString(), color = Ink, style = MaterialTheme.typography.headlineLarge)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(name, color = Ink, style = MaterialTheme.typography.titleLarge)
                Text(description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text(openLabel, color = if (openLabel.startsWith("Open")) Color(0xFF1F6D3A) else Muted)
            }
            PillButton(if (subscribed) "Subscribed" else "Subscribe", subscribed, onSubscribe)
        }
        DividerLine()
    }
}

@Composable
private fun MenuItemRow(item: MenuItem, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onAdd).padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.name, color = Ink, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(item.description, color = Muted)
            Spacer(Modifier.height(4.dp))
            Text("KES ${item.price}", color = Ink, style = MaterialTheme.typography.titleLarge)
        }
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFF2E8D5)),
            contentAlignment = Alignment.Center,
        ) {
            Text(item.name.first().toString(), color = Muted, style = MaterialTheme.typography.displaySmall)
        }
        Box(
            Modifier
                .padding(start = 8.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = Ink, style = MaterialTheme.typography.headlineLarge)
        }
    }
    DividerLine()
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ItemOptionsSheet(
    item: MenuItem,
    onDismiss: () -> Unit,
    onAdd: (CartLine) -> Unit,
) {
    var size by remember { mutableStateOf("Regular") }
    val extras = remember { mutableStateListOf<String>() }
    val extraPrices = mapOf("Extra masala" to 20, "Add a smokie" to 50, "Extra sauce" to 10)
    val extraCost = extras.sumOf { extraPrices[it] ?: 0 }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Screen) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(item.name, color = Ink, style = MaterialTheme.typography.displaySmall)
            Text(item.description, color = Muted)
            Spacer(Modifier.height(24.dp))
            Text("SIZE", color = Muted, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Regular", "Large +40").forEach { option ->
                    PillButton(option, selected = size == option.substringBefore(" +")) {
                        size = if (option.startsWith("Large")) "Large" else "Regular"
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("EXTRAS", color = Muted, style = MaterialTheme.typography.titleMedium)
            extraPrices.forEach { (label, cost) ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        if (label in extras) extras.remove(label) else extras.add(label)
                    }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = label in extras, onCheckedChange = {
                        if (it) extras.add(label) else extras.remove(label)
                    })
                    Text(label, modifier = Modifier.weight(1f), color = Ink)
                    Text("+$cost", color = Muted)
                }
                DividerLine()
            }
            Spacer(Modifier.height(18.dp))
            PrimaryAction("Add · KES ${item.price + extraCost + if (size == "Large") 40 else 0}") {
                onAdd(
                    CartLine(
                        item = item,
                        size = size,
                        extras = extras.toList(),
                        extraCost = extraCost + if (size == "Large") 40 else 0,
                    )
                )
            }
        }
    }
}

@Composable
private fun PaymentOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Screen,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Ink else Border),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = Ink, style = MaterialTheme.typography.titleLarge)
            Text(if (selected) "⦿" else "◯", color = if (selected) Ink else Border)
        }
    }
}

@Composable
private fun ProfileValue(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(label, color = Muted, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Text(value, color = Ink, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(14.dp))
        DividerLine()
    }
}

@Composable
private fun PillButton(text: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(1.dp, if (selected) Ink else Border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) Ink else Screen,
            contentColor = if (selected) Color.White else Ink,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CartQuantityControl(
    quantity: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuantityButton(label = "−", onClick = onDecrease)
        Text(
            text = quantity.toString(),
            modifier = Modifier.padding(horizontal = 12.dp),
            color = Ink,
            style = MaterialTheme.typography.titleMedium,
        )
        QuantityButton(label = "+", onClick = onIncrease)
    }
}

@Composable
private fun QuantityButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFFF0EEE7))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Ink, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun OutlineAction(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(1.5.dp, Ink),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
    }
}

@Composable
private fun PrimaryAction(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun BackLabel(onClick: () -> Unit) {
    Text(
        "‹",
        modifier = Modifier.clickable(onClick = onClick).padding(bottom = 20.dp),
        color = Ink,
        style = MaterialTheme.typography.displaySmall,
    )
}

@Composable
private fun DividerLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE7E4DC)))
}

private fun Modifier.widthLine(width: androidx.compose.ui.unit.Dp): Modifier =
    this.then(Modifier.size(width = width, height = 1.dp))
