package com.mtaani.app.presentation.vendor.shop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mtaani.app.core.navigation.AppRoute
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID

private val SetupBackground = Color(0xFFFBF9F3)
private val SetupInk = Color(0xFF141414)
private val SetupMuted = Color(0xFF6B6B66)
private val SetupBorder = Color(0xFFD8D5CD)
private val SetupAccent = Color(0xFFC2410C)
private val ShopCategories = listOf("Fries and snacks", "Juice", "Bakery", "Butchery", "Groceries", "Other")
private val DeliveryRadii = listOf(1, 2, 5)

private data class VendorMenuItem(
    val id: String,
    val name: String,
    val description: String,
    val price: Int,
    val available: Boolean = true,
)

private data class VendorOrder(
    val number: String,
    val customerName: String,
    val location: String,
    val items: String,
    val total: Int,
    val status: String,
)
@Serializable
private data class VendorShopRecord(
    val id: String,
    val slug: String,
    val name: String,
    val category: String = "Other",
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("business_phone") val businessPhone: String? = null,
    @SerialName("location_label") val locationLabel: String? = null,
    @SerialName("delivery_radius_km") val deliveryRadiusKm: Int = 2,
    @SerialName("opens_at") val opensAt: String = "07:00",
    @SerialName("closes_at") val closesAt: String = "21:00",
    @SerialName("delivery_fee") val deliveryFee: Int = 50,
    @SerialName("minimum_order") val minimumOrder: Int = 0,
    @SerialName("mpesa_number") val mpesaNumber: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
private data class VendorShopInsert(
    val slug: String,
    val name: String,
    val category: String,
    @SerialName("business_phone") val businessPhone: String,
    @SerialName("location_label") val locationLabel: String,
    @SerialName("delivery_radius_km") val deliveryRadiusKm: Int,
    @SerialName("opens_at") val opensAt: String,
    @SerialName("closes_at") val closesAt: String,
    @SerialName("delivery_fee") val deliveryFee: Int,
    @SerialName("minimum_order") val minimumOrder: Int,
    @SerialName("mpesa_number") val mpesaNumber: String,
    @SerialName("logo_url") val logoUrl: String? = null,
)

@Serializable
private data class ShopActiveUpdate(
    @SerialName("is_active") val isActive: Boolean,
)

@Composable
fun VendorShopSetupScreen(navController: NavHostController) {
    val supabase: SupabaseClient = koinInject()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(1) }
    var shopName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ShopCategories.first()) }
    var businessPhone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var deliveryRadius by remember { mutableStateOf(2) }
    var opensAt by remember { mutableStateOf("07:00") }
    var closesAt by remember { mutableStateOf("21:00") }
    var deliveryFee by remember { mutableStateOf("50") }
    var minimumOrder by remember { mutableStateOf("100") }
    var mpesaNumber by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf<Uri?>(null) }
    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadingExistingShop by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var createdShop by remember { mutableStateOf<VendorShopRecord?>(null) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        logoUri = uri
    }

    LaunchedEffect(logoUri) {
        logoBitmap = logoUri?.let { uri ->
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
            }
        }
    }

    LaunchedEffect(supabase) {
        try {
            val user = supabase.auth.retrieveUserForCurrentSession()
            val existingShop = supabase.from("shops").select {
                filter { eq("owner_id", user.id) }
                limit(1)
            }.decodeList<VendorShopRecord>().firstOrNull()
            if (existingShop != null) {
                navController.navigate(AppRoute.VendorDashboard.route(existingShop.id)) {
                    popUpTo(AppRoute.VendorShopSetup.route) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } catch (exception: Exception) {
            error = exception.message ?: "Could not check your existing shop"
        } finally {
            loadingExistingShop = false
        }
    }

    fun validateStepOne(): Boolean {
        error = when {
            shopName.isBlank() -> "Enter your shop name."
            businessPhone.toKenyanPhone() == null -> "Enter a valid Kenyan business phone number."
            else -> null
        }
        return error == null
    }

    fun validateStepTwo(): Boolean {
        error = when {
            location.isBlank() -> "Enter your shop location or area."
            !opensAt.isValidTime() -> "Enter the opening time as HH:mm."
            !closesAt.isValidTime() -> "Enter the closing time as HH:mm."
            deliveryFee.toIntOrNull() == null || deliveryFee.toInt() < 0 -> "Enter a valid delivery fee."
            minimumOrder.toIntOrNull() == null || minimumOrder.toInt() < 0 -> "Enter a valid minimum order."
            else -> null
        }
        return error == null
    }

    fun createShop() {
        if (!validateStepOne() || !validateStepTwo()) return
        val validMpesaNumber = mpesaNumber.toKenyanPhone()
        if (validMpesaNumber == null) {
            error = "Enter a valid Kenyan M-Pesa number."
            return
        }
        saving = true
        error = null
        scope.launch {
            try {
                val user = supabase.auth.retrieveUserForCurrentSession()
                supabase.postgrest.rpc("enable_vendor_account")

                val logoUrl = logoUri?.let { uri ->
                    uploadShopLogo(context, supabase, user.id, uri)
                }
                val slug = "${shopName.toShopSlug()}-${user.id.takeLast(8)}"
                supabase.from("shops").insert(
                    VendorShopInsert(
                        slug = slug,
                        name = shopName.trim(),
                        category = category,
                        businessPhone = businessPhone.toKenyanPhone()!!,
                        locationLabel = location.trim(),
                        deliveryRadiusKm = deliveryRadius,
                        opensAt = opensAt,
                        closesAt = closesAt,
                        deliveryFee = deliveryFee.toInt(),
                        minimumOrder = minimumOrder.toInt(),
                        mpesaNumber = validMpesaNumber,
                        logoUrl = logoUrl,
                    ),
                )
                createdShop = supabase.from("shops").select {
                    filter {
                        eq("owner_id", user.id)
                        eq("slug", slug)
                    }
                    limit(1)
                }.decodeList<VendorShopRecord>().single()
            } catch (exception: Exception) {
                error = exception.message ?: "Could not create your shop"
            } finally {
                saving = false
            }
        }
    }

    if (createdShop != null) {
        VendorShopReadyScreen(
            shopName = createdShop!!.name,
            onDashboard = {
                navController.navigate(AppRoute.VendorDashboard.route(createdShop!!.id)) {
                    popUpTo(AppRoute.VendorShopSetup.route) { inclusive = true }
                    launchSingleTop = true
                }
            },
        )
        return
    }

    if (loadingExistingShop) {
        Box(
            Modifier.fillMaxSize().background(SetupBackground),
            contentAlignment = Alignment.Center,
        ) {
            Text("Checking your shop…", color = SetupMuted)
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(SetupBackground)
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        SetupProgress(step)
        Text("Step $step of 3", color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(20.dp))

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            when (step) {
                1 -> {
                    Text("Tell us about your shop", color = SetupInk, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .size(88.dp)
                                .clickable { logoPicker.launch("image/*") },
                            shape = CircleShape,
                            color = SetupBackground,
                            border = androidx.compose.foundation.BorderStroke(1.dp, SetupBorder),
                        ) {
                            if (logoBitmap != null) {
                                Image(
                                    bitmap = logoBitmap!!.asImageBitmap(),
                                    contentDescription = "Selected shop logo",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("+", color = SetupMuted, style = MaterialTheme.typography.displaySmall)
                                }
                            }
                        }
                        Text(
                            if (logoUri == null) "Add a logo. Optional, and you can change it later."
                            else "Logo selected. Tap to choose another.",
                            modifier = Modifier.padding(start = 16.dp),
                            color = SetupMuted,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    SetupField(
                        label = "Shop name",
                        value = shopName,
                        onValueChange = { shopName = it },
                        placeholder = "Juja Fries Corner",
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("What do you sell?", color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(10.dp))
                    ShopCategories.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { option ->
                                FilterChip(
                                    selected = category == option,
                                    onClick = { category = option },
                                    label = { Text(option) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SetupPhoneField(
                        label = "Business phone",
                        value = businessPhone,
                        onValueChange = { businessPhone = it },
                    )
                }

                2 -> {
                    Text("Where and when", color = SetupInk, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(24.dp))
                    ShopMapPreview()
                    Spacer(Modifier.height(18.dp))
                    SetupField(
                        label = "Shop location / area",
                        value = location,
                        onValueChange = { location = it },
                        placeholder = "Hostel B, Juja",
                    )
                    Spacer(Modifier.height(18.dp))
                    Text("Delivery radius", color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DeliveryRadii.forEach { radius ->
                            ChoiceButton(
                                text = "$radius km",
                                selected = deliveryRadius == radius,
                                modifier = Modifier.weight(1f),
                            ) { deliveryRadius = radius }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SetupField(
                            label = "Opens",
                            value = opensAt,
                            onValueChange = { opensAt = it },
                            placeholder = "07:00",
                            modifier = Modifier.weight(1f),
                        )
                        SetupField(
                            label = "Closes",
                            value = closesAt,
                            onValueChange = { closesAt = it },
                            placeholder = "21:00",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SetupField(
                            label = "Delivery fee (KES)",
                            value = deliveryFee,
                            onValueChange = { deliveryFee = it },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        SetupField(
                            label = "Minimum order (KES)",
                            value = minimumOrder,
                            onValueChange = { minimumOrder = it },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                else -> {
                    Text("How do you get paid?", color = SetupInk, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Customer payments and payouts use this M-Pesa number.",
                        color = SetupMuted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(28.dp))
                    SetupPhoneField(
                        label = "M-Pesa number",
                        value = mpesaNumber,
                        onValueChange = { mpesaNumber = it },
                    )
                    Spacer(Modifier.height(28.dp))
                    SummaryRow("Shop", shopName.ifBlank { "Your shop" })
                    SummaryRow("Delivery", "$deliveryRadius km · KES ${deliveryFee.ifBlank { "0" }}")
                    SummaryRow("Hours", "$opensAt to $closesAt")
                    Spacer(Modifier.height(22.dp))
                    Text(
                        "Next, add your menu so customers in your area can find and subscribe to your shop.",
                        color = SetupMuted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Demo setup: payments are not connected in the customer app yet.",
                        color = SetupAccent,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        error?.let {
            Text(it, color = SetupAccent, modifier = Modifier.padding(vertical = 8.dp))
        }
        when (step) {
            1 -> SetupPrimaryButton("Continue", enabled = !saving) {
                if (validateStepOne()) {
                    error = null
                    step = 2
                }
            }
            2 -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SetupSecondaryButton("Back", Modifier.weight(1f)) {
                    error = null
                    step = 1
                }
                SetupPrimaryButton("Continue", Modifier.weight(1f)) {
                    if (validateStepTwo()) {
                        error = null
                        step = 3
                    }
                }
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SetupSecondaryButton("Back", Modifier.weight(1f)) {
                    error = null
                    step = 2
                }
                SetupPrimaryButton(
                    if (saving) "Creating…" else "Create my shop",
                    modifier = Modifier.weight(1f),
                    enabled = !saving,
                    onClick = ::createShop,
                )
            }
        }
    }
}

@Composable
fun VendorDashboardScreen(navController: NavHostController, shopId: String) {
    val supabase: SupabaseClient = koinInject()
    val scope = rememberCoroutineScope()
    var shop by remember { mutableStateOf<VendorShopRecord?>(null) }
    var selectedTab by remember { mutableStateOf("Orders") }
    var error by remember { mutableStateOf<String?>(null) }
    var updating by remember { mutableStateOf(false) }

    LaunchedEffect(supabase, shopId) {
        try {
            shop = supabase.from("shops").select {
                filter { eq("id", shopId) }
                limit(1)
            }.decodeList<VendorShopRecord>().singleOrNull()
            if (shop == null) error = "This shop is unavailable."
        } catch (exception: Exception) {
            error = exception.message ?: "Could not load your shop"
        }
    }

    Scaffold(
        containerColor = SetupBackground,
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Column {
                    Text("Today", color = SetupMuted)
                    Text("KES 0", color = SetupInk, style = MaterialTheme.typography.titleLarge)
                }
                Column {
                    Text("Orders", color = SetupMuted)
                    Text("0", color = SetupInk, style = MaterialTheme.typography.titleLarge)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
            Text("Vendor", color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    shop?.name ?: "Your shop",
                    modifier = Modifier.weight(1f),
                    color = SetupInk,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (shop?.isActive == true) "Open" else "Closed", color = SetupInk)
                    Switch(
                        checked = shop?.isActive == true,
                        enabled = shop != null && !updating,
                        onCheckedChange = { isOpen ->
                            val currentShop = shop ?: return@Switch
                            updating = true
                            scope.launch {
                                try {
                                    supabase.from("shops").update(ShopActiveUpdate(isOpen)) {
                                        filter { eq("id", currentShop.id) }
                                    }
                                    shop = currentShop.copy(isActive = isOpen)
                                    error = null
                                } catch (exception: Exception) {
                                    error = exception.message ?: "Could not update shop status"
                                } finally {
                                    updating = false
                                }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFF0EEE7))
                    .padding(4.dp),
            ) {
                listOf("Orders", "Menu", "Wallet").forEach { tab ->
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selectedTab == tab) Color.White else Color.Transparent)
                            .clickable { selectedTab = tab }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tab,
                            color = if (selectedTab == tab) SetupInk else SetupMuted,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            error?.let {
                Text(it, color = SetupAccent, modifier = Modifier.padding(top = 12.dp))
            }
            when (selectedTab) {
                "Orders" -> VendorOrdersPanel()
                "Menu" -> VendorMenuEditor()
                "Wallet" -> VendorWalletPanel()
            }
            OutlinedButton(
                onClick = {
                    navController.navigate(AppRoute.CustomerHome.route) {
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text("Switch to customer app", color = SetupInk)
            }
        }
    }
}

@Composable
private fun VendorOrdersPanel() {
    val orders = remember {
        mutableStateListOf(
            VendorOrder("0214", "Wanjiru", "Hostel B, Juja", "2 × Chips masala (Large)\n1 × Passion juice", 410, "New"),
            VendorOrder("0213", "Brian", "Gate C, Juja", "1 × Fried chicken\n1 × Plain chips", 400, "Preparing"),
            VendorOrder("0212", "Achieng", "Home, Juja", "1 × Chips and sausage", 160, "Ready"),
        )
    }

    Column(Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SetupInk,
        ) {
            Text(
                "  ${orders.count { it.status == "New" }}  new, waiting for you",
                modifier = Modifier.padding(18.dp),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            orders.forEachIndexed { index, order ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SetupBorder),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${order.number} · ${order.customerName}",
                                    color = SetupInk,
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(order.location, color = SetupMuted)
                            }
                            Text(
                                order.status,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (order.status == "New") Color(0xFFFFEBC1)
                                        else if (order.status == "Ready") Color(0xFFDDF2E2)
                                        else Color(0xFFF0EEE7),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                color = SetupInk,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(order.items, color = SetupInk, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(SetupBorder))
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                "Paid via M-Pesa",
                                modifier = Modifier.weight(1f),
                                color = SetupMuted,
                            )
                            Text("KES ${order.total}", color = SetupInk, style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(12.dp))
                        when (order.status) {
                            "New" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { orders[index] = order.copy(status = "Rejected") },
                                    modifier = Modifier.weight(1f).height(54.dp),
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    Text("Reject", color = SetupInk)
                                }
                                Button(
                                    onClick = { orders[index] = order.copy(status = "Preparing") },
                                    modifier = Modifier.weight(1f).height(54.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SetupInk),
                                ) {
                                    Text("Accept order", color = Color.White)
                                }
                            }
                            "Preparing" -> Button(
                                onClick = { orders[index] = order.copy(status = "Ready") },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SetupInk),
                            ) {
                                Text("Mark ready", color = Color.White)
                            }
                            "Ready" -> OutlinedButton(
                                onClick = { orders[index] = order.copy(status = "Delivered") },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Text("Mark delivered", color = SetupInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorMenuEditor() {
    val menuItems = remember {
        mutableStateListOf(
            VendorMenuItem("1", "Plain chips", "Hand-cut and lightly salted.", 100),
            VendorMenuItem("2", "Chips masala", "Tossed in spiced masala.", 130),
            VendorMenuItem("3", "Chips and sausage", "A full portion with sausage.", 160),
        )
    }
    var editing by remember { mutableStateOf<VendorMenuItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        Button(
            onClick = {
                editing = null
                showEditor = true
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SetupInk),
        ) {
            Text("＋ Add menu item", color = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            menuItems.forEachIndexed { index, item ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SetupBorder),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF2E8D5)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(item.name.first().toString(), color = SetupMuted, style = MaterialTheme.typography.headlineSmall)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(item.name, color = SetupInk, style = MaterialTheme.typography.titleLarge)
                                Text(item.description, color = SetupMuted)
                                Text("KES ${item.price}", color = SetupInk)
                            }
                            Switch(
                                checked = item.available,
                                onCheckedChange = { available ->
                                    menuItems[index] = item.copy(available = available)
                                },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    editing = item
                                    showEditor = true
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Edit", color = SetupInk)
                            }
                            OutlinedButton(
                                onClick = { menuItems.removeAt(index) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Remove", color = SetupAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MenuItemEditorDialog(
            item = editing,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                val existingIndex = menuItems.indexOfFirst { it.id == saved.id }
                if (existingIndex >= 0) menuItems[existingIndex] = saved
                else menuItems.add(saved)
                showEditor = false
            },
        )
    }
}

@Composable
private fun MenuItemEditorDialog(
    item: VendorMenuItem?,
    onDismiss: () -> Unit,
    onSave: (VendorMenuItem) -> Unit,
) {
    var name by remember(item) { mutableStateOf(item?.name.orEmpty()) }
    var description by remember(item) { mutableStateOf(item?.description.orEmpty()) }
    var price by remember(item) { mutableStateOf(item?.price?.toString().orEmpty()) }
    var available by remember(item) { mutableStateOf(item?.available ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SetupBackground,
        title = { Text(if (item == null) "Add menu item" else "Edit menu item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SetupField("Item name", name, { name = it }, placeholder = "Plain chips")
                SetupField("Description", description, { description = it }, placeholder = "Fresh and lightly salted")
                SetupField("Price (KES)", price, { price = it }, keyboardType = KeyboardType.Number)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = available, onCheckedChange = { available = it })
                    Text("Available to customers", color = SetupInk)
                }
                OutlinedButton(onClick = { /* Photo picker is added when Storage is connected. */ }) {
                    Text("Add or change photo", color = SetupInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = price.toIntOrNull()
                    if (name.isNotBlank() && parsedPrice != null && parsedPrice >= 0) {
                        onSave(
                            VendorMenuItem(
                                id = item?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                description = description.trim().ifBlank { "No description" },
                                price = parsedPrice,
                                available = available,
                            ),
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SetupInk),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = SetupInk)
            }
        },
    )
}

@Composable
private fun VendorWalletPanel() {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SetupInk,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Available wallet", color = Color(0xFFEAE7DF))
                Text("KES 7,340", color = Color.White, style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { /* Connected to payout setup later. */ },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Set payout M-Pesa", color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Recent activity", color = SetupInk, style = MaterialTheme.typography.titleLarge)
        listOf(
            "Order 0214" to "+KES 410",
            "Order 0213" to "+KES 400",
            "Platform fee" to "-KES 45",
        ).forEach { (label, amount) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, color = SetupMuted)
                Text(amount, color = if (amount.startsWith("-")) SetupAccent else SetupInk)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(SetupBorder))
        }
    }
}

@Composable
private fun VendorShopReadyScreen(shopName: String, onDashboard: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(SetupBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        SetupProgress(3)
        Text("Step 3 of 3", color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = SetupInk,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("✓", color = Color.White, style = MaterialTheme.typography.headlineLarge)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Your shop is ready", color = SetupInk, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            Text(
                "$shopName is saved. Add menu items next, then open your shop to start receiving orders.",
                color = SetupMuted,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        SetupPrimaryButton("Go to dashboard", onClick = onDashboard)
    }
}

@Composable
private fun SetupProgress(step: Int) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (index < step) SetupInk else SetupBorder),
            )
        }
    }
}

@Composable
private fun ShopMapPreview() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFFEDEAE3)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val gap = 48.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(SetupBorder, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height))
                x += gap
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(SetupBorder, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y))
                y += gap
            }
        }
        Surface(shape = CircleShape, color = SetupInk) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Filled.Place,
                contentDescription = "Shop location",
                modifier = Modifier.padding(10.dp).size(28.dp),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun SetupField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun SetupPhoneField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(label, color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("+254", color = SetupInk, style = MaterialTheme.typography.titleLarge)
            SetupField(
                label = "",
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.padding(start = 8.dp),
                placeholder = "712 345 678",
                keyboardType = KeyboardType.Phone,
            )
        }
    }
}

@Composable
private fun ChoiceButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SetupInk, contentColor = Color.White),
        ) {
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(54.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(text, color = SetupInk, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = SetupMuted, style = MaterialTheme.typography.bodyLarge)
        Text(value, color = SetupInk, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(SetupBorder))
}

@Composable
private fun SetupPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SetupInk, contentColor = Color.White),
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun SetupSecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Text(text, color = SetupInk, style = MaterialTheme.typography.titleLarge)
    }
}

private fun String.toKenyanPhone(): String? {
    var digits = filter(Char::isDigit)
    if (digits.startsWith("254")) digits = digits.removePrefix("254")
    if (digits.startsWith("0")) digits = digits.removePrefix("0")
    return digits.takeIf { it.length == 9 }?.let { "+254$it" }
}

private fun String.isValidTime(): Boolean =
    Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(this)

private fun String.toShopSlug(): String =
    lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .ifBlank { "shop" }

private suspend fun uploadShopLogo(
    context: Context,
    supabase: SupabaseClient,
    userId: String,
    uri: Uri,
): String = withContext(Dispatchers.IO) {
    val bitmap = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
        ?: error("Could not read the selected logo")
    val largestDimension = maxOf(bitmap.width, bitmap.height)
    val resized = if (largestDimension > 1024) {
        val scale = 1024f / largestDimension
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val bytes = ByteArrayOutputStream().use { output ->
        resized.compress(Bitmap.CompressFormat.JPEG, 85, output)
        output.toByteArray()
    }
    val path = "$userId/${UUID.randomUUID()}.jpg"
    supabase.storage.from("shop-logos").upload(path, bytes)
    supabase.storage.from("shop-logos").publicUrl(path)
}
