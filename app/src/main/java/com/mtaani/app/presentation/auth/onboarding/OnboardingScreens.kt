package com.mtaani.app.presentation.auth.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.google.android.gms.auth.api.phone.SmsRetriever
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.koin.compose.koinInject
import com.mtaani.app.core.auth.OtpSmsRetrieverState
import com.mtaani.app.core.designsystem.MtaaniTokens
import com.mtaani.app.core.navigation.AuthRoute

private val PageBackground = Color(0xFFFBF9F3)
private val MutedText = Color(0xFF6B6B66)
private val Ink = Color(0xFF141414)
private val InputBorder = Color(0xFFD9D7D0)
private val Accent = Color(0xFFC2410C)
private val OnboardingMargin = 24.dp

@Serializable
private data class AddressInsert(
    val label: String,
    val lat: Double?,
    val lng: Double?,
    val notes: String?,
)

private fun normalizedPhone(phoneDigits: String): String = "+254$phoneDigits"

private fun NavHostController.onboardingString(key: String, defaultValue: String = ""): String =
    getBackStackEntry(AuthRoute.Root).savedStateHandle[key] ?: defaultValue

private fun NavHostController.setOnboardingString(key: String, value: String) {
    getBackStackEntry(AuthRoute.Root).savedStateHandle[key] = value
}

@Composable
fun WelcomeScreen(navController: NavHostController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .navigationBarsPadding()
            .padding(horizontal = OnboardingMargin, vertical = MtaaniTokens.SpaceLg),
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color(0xFFC2410C)),
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceLg))
        Text(
            text = "mtaani",
            style = MaterialTheme.typography.displayLarge,
            color = Ink,
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceSm))
        Text(
            text = "Your neighbourhood shops,\none tap away.",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Normal,
            ),
            color = MutedText,
        )
        Spacer(Modifier.weight(1f))
        PrimaryActionButton(
            text = "Get started",
            onClick = {
                navController.navigate(AuthRoute.Email)
            },
        )
        Text(
            text = "I already have an account",
            modifier = Modifier
                .fillMaxWidth()
                .clickableWithoutRipple {
                    navController.navigate(AuthRoute.Phone)
                }
                .padding(top = MtaaniTokens.SpaceLg),
            style = MaterialTheme.typography.titleLarge,
            color = MutedText,
                textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PhoneAuthScreen(navController: NavHostController) {
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val supabase: SupabaseClient = koinInject()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current
    val email = navController.onboardingString("email")

    OnboardingScaffold(
        onBack = { navController.popBackStack() },
        title = "Add your phone number",
        description = "We'll text you a code so shops can reach you about your order.",
        buttonText = if (loading) "Sending..." else "Send code",
        onContinue = {
            if (phone.length < 9) {
                error = "Enter a valid 9-digit phone number"
            } else {
                loading = true
                error = null
                val e164Phone = normalizedPhone(phone)
                OtpSmsRetrieverState.reset()
                SmsRetriever.getClient(context).startSmsRetriever()
                    .addOnCompleteListener { task ->
                        OtpSmsRetrieverState.setListening(task.isSuccessful)
                        coroutineScope.launch {
                            try {
                                supabase.auth.signInWith(OTP) {
                                    this.phone = e164Phone
                                    data = buildJsonObject {
                                        if (email.isNotBlank()) put("email", email)
                                    }
                                }
                                navController.navigate(AuthRoute.otp(e164Phone))
                            } catch (exception: Exception) {
                                error = exception.message ?: "Could not send the verification code"
                            } finally {
                                loading = false
                            }
                        }
                    }
            }
        },
    ) {
        RoundedInput(
            label = "Phone number",
            value = phone,
            onValueChange = { phone = it.filter(Char::isDigit).take(9) },
            prefix = "+254",
            placeholder = "712 345 678",
            keyboardType = KeyboardType.Phone,
        )
        error?.let {
            Spacer(Modifier.height(MtaaniTokens.SpaceSm))
            Text(it, color = Color(0xFFB42318), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun EmailAuthScreen(navController: NavHostController) {
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    OnboardingScaffold(
        onBack = { navController.popBackStack() },
        title = "What's your email?",
        description = "That's all we need to create your account. No password to remember.",
        buttonText = "Continue",
        onContinue = {
            val trimmedEmail = email.trim()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                error = "Enter a valid email address"
            } else {
                navController.setOnboardingString("email", trimmedEmail)
                navController.navigate(AuthRoute.Phone)
            }
        },
    ) {
        RoundedInput(
            label = "Email",
            value = email,
            onValueChange = { email = it },
            placeholder = "you@example.com",
            keyboardType = KeyboardType.Email,
        )
        error?.let {
            Spacer(Modifier.height(MtaaniTokens.SpaceSm))
            Text(it, color = Color(0xFFB42318), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun OtpScreen(navController: NavHostController, phone: String) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val supabase: SupabaseClient = koinInject()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val receivedCode by OtpSmsRetrieverState.code.collectAsState()
    val isListeningForCode by OtpSmsRetrieverState.listening.collectAsState()

    fun verifyCode(token: String) {
        if (loading) return
        if (!Regex("^\\d{6}$").matches(token)) {
            error = "Enter the 6-digit code"
            return
        }

        loading = true
        error = null
        coroutineScope.launch {
            try {
                supabase.auth.verifyPhoneOtp(
                    type = OtpType.Phone.SMS,
                    phone = phone,
                    token = token,
                )
                navController.navigate(AuthRoute.Location)
            } catch (exception: Exception) {
                error = exception.message ?: "The verification code is not valid"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(receivedCode) {
        val token = receivedCode ?: return@LaunchedEffect
        code = token
        OtpSmsRetrieverState.clearCode()
        verifyCode(token)
    }

    OnboardingScaffold(
        onBack = { navController.popBackStack() },
        title = "Enter the code",
        description = "Sent to ${phone.ifBlank { "+254 712 345 678" }}",
        buttonText = if (loading) "Verifying..." else "Verify",
        onContinue = { verifyCode(code) },
    ) {
        OtpInput(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(6) },
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceMd))
        Text(
            text = if (isListeningForCode == false) {
                "Automatic detection stopped. Enter the code manually."
            } else {
                "We'll detect the code automatically when it arrives."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MutedText,
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceMd))
        Text(
            text = "Resend code in 0:30",
            style = MaterialTheme.typography.bodyLarge,
            color = MutedText,
        )
        Spacer(Modifier.height(96.dp))
        OtpKeypad(
            onDigit = { digit ->
                if (code.length < 6) code += digit
            },
            onBackspace = {
                if (code.isNotEmpty()) code = code.dropLast(1)
            },
        )
        error?.let {
            Spacer(Modifier.height(MtaaniTokens.SpaceSm))
            Text(it, color = Color(0xFFB42318), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun LocationScreen(navController: NavHostController) {
    var notes by remember { mutableStateOf("") }
    var deliveryArea by remember { mutableStateOf("") }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var locationStatus by remember { mutableStateOf("Requesting location permission…") }
    var selectedType by remember { mutableStateOf("Home") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val supabase: SupabaseClient = koinInject()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val hasFineLocation = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val hasCoarseLocation = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasFineLocation || hasCoarseLocation) {
            locationStatus = "Finding your location…"
            requestCurrentLocation(context, hasFineLocation) { location ->
                currentLocation = location
                if (location != null) {
                    if (deliveryArea.isBlank()) deliveryArea = "Current location"
                    locationStatus = "Location found. You can edit the delivery area below."
                } else {
                    locationStatus = "Could not determine location. Enter your delivery area below."
                }
            }
        } else {
            locationStatus = "Location permission denied. Enter your delivery area below."
        }
    }

    LaunchedEffect(Unit) {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .navigationBarsPadding()
            .padding(horizontal = OnboardingMargin, vertical = MtaaniTokens.SpaceLg),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Where should we\ndeliver?",
                style = MaterialTheme.typography.displaySmall,
                color = Ink,
            )
            Spacer(Modifier.height(MtaaniTokens.SpaceSm))
            Text(
                text = "Share your location so sellers can deliver to the right place. You can also enter an area manually.",
                style = MaterialTheme.typography.bodyLarge,
                color = MutedText,
            )
            Spacer(Modifier.height(MtaaniTokens.SpaceLg))
            LocationMap()
            Spacer(Modifier.height(MtaaniTokens.SpaceSm))
            Text(
                text = "⌾  Use my current location",
                modifier = Modifier.clickable {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ),
                    )
                },
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
            )
            Text(
                text = locationStatus,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText,
            )
            Spacer(Modifier.height(MtaaniTokens.SpaceMd))
            Row(horizontalArrangement = Arrangement.spacedBy(MtaaniTokens.SpaceSm)) {
                listOf("Home", "Hostel", "Work").forEach { type ->
                    LocationTypeChip(
                        label = type,
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                    )
                }
            }
            Spacer(Modifier.height(MtaaniTokens.SpaceLg))
            RoundedInput(
                label = "Delivery area or address",
                value = deliveryArea,
                onValueChange = { deliveryArea = it },
                placeholder = "Estate, street, building",
                keyboardType = KeyboardType.Text,
            )
            Spacer(Modifier.height(MtaaniTokens.SpaceMd))
            RoundedInput(
                label = "Delivery notes (optional)",
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Gate, floor, landmark",
                keyboardType = KeyboardType.Text,
                singleLine = false,
            )
            error?.let {
                Spacer(Modifier.height(MtaaniTokens.SpaceSm))
                Text(it, color = Color(0xFFB42318), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(MtaaniTokens.SpaceMd))
        PrimaryActionButton(
            text = if (loading) "Saving..." else "Confirm location",
            onClick = {
                if (deliveryArea.isBlank() && currentLocation == null) {
                    error = "Allow location access or enter your delivery area"
                } else {
                    loading = true
                    error = null
                    coroutineScope.launch {
                        try {
                            supabase.from("addresses").insert(
                                AddressInsert(
                                    label = "$selectedType · ${deliveryArea.trim().ifBlank { "Current location" }}",
                                    lat = currentLocation?.latitude,
                                    lng = currentLocation?.longitude,
                                    notes = notes.ifBlank { null },
                                )
                            )
                            navController.navigate("customer/home") {
                                popUpTo(AuthRoute.Root) { inclusive = true }
                            }
                        } catch (exception: Exception) {
                            error = exception.message ?: "Could not save the delivery location"
                        } finally {
                            loading = false
                        }
                    }
                }
            },
        )
    }
}

private fun requestCurrentLocation(
    context: Context,
    hasFineLocation: Boolean,
    onLocation: (Location?) -> Unit,
) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val candidates = buildList {
        if (hasFineLocation) add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
    }.filter(locationManager::isProviderEnabled)

    fun requestProvider(index: Int) {
        val provider = candidates.getOrNull(index)
        if (provider == null) {
            onLocation(null)
            return
        }

        try {
            locationManager.getCurrentLocation(
                provider,
                CancellationSignal(),
                context.mainExecutor,
            ) { location ->
                if (location != null) onLocation(location) else requestProvider(index + 1)
            }
        } catch (_: SecurityException) {
            requestProvider(index + 1)
        }
    }

    requestProvider(0)
}

@Composable
private fun OnboardingScaffold(
    onBack: () -> Unit,
    title: String,
    description: String,
    buttonText: String,
    onContinue: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .navigationBarsPadding()
            .padding(horizontal = OnboardingMargin, vertical = MtaaniTokens.SpaceLg),
    ) {
        Text(
            text = "‹",
            modifier = Modifier
                .size(32.dp)
                .clickableWithoutRipple(onClick = onBack),
            style = MaterialTheme.typography.displaySmall,
            color = Ink,
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceXl))
        Text(text = title, style = MaterialTheme.typography.displaySmall, color = Ink)
        Spacer(Modifier.height(MtaaniTokens.SpaceMd))
        Text(text = description, style = MaterialTheme.typography.bodyLarge, color = MutedText)
        Spacer(Modifier.height(MtaaniTokens.SpaceXl))
        content()
        Spacer(Modifier.weight(1f))
        PrimaryActionButton(text = buttonText, onClick = onContinue)
    }
}

@Composable
private fun RoundedInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    prefix: String? = null,
    singleLine: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(22.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = Ink,
        )
        Spacer(Modifier.height(MtaaniTokens.SpaceSm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (singleLine) 68.dp else 112.dp)
                .clip(shape)
                .background(Color.White)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Accent else InputBorder,
                    shape = shape,
                )
                .padding(
                    horizontal = MtaaniTokens.SpaceMd,
                    vertical = if (singleLine) 0.dp else MtaaniTokens.SpaceMd,
                ),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (prefix != null) {
                Text(
                    text = prefix,
                    style = MaterialTheme.typography.titleLarge,
                    color = MutedText,
                )
                Spacer(Modifier.width(MtaaniTokens.SpaceSm))
                Box(
                    Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(InputBorder),
                )
                Spacer(Modifier.width(MtaaniTokens.SpaceMd))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (singleLine) 28.dp else 76.dp),
                textStyle = MaterialTheme.typography.titleLarge.copy(color = Ink),
                cursorBrush = SolidColor(Accent),
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 3,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    Box(
                        contentAlignment = if (singleLine) {
                            Alignment.CenterStart
                        } else {
                            Alignment.TopStart
                        },
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.titleLarge,
                                color = MutedText,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
    }
}

@Composable
private fun OtpInput(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.headlineMedium.copy(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(MtaaniTokens.SpaceSm)) {
                repeat(6) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (index < value.length) Color(0xFFFFF5EF) else Color.White,
                            )
                            .border(
                                width = if (index == value.length) 2.dp else 1.dp,
                                color = if (index == value.length) Accent else InputBorder,
                                shape = RoundedCornerShape(18.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = value.getOrNull(index)?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ink,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun OtpKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "⌫"),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = MtaaniTokens.SpaceMd),
        verticalArrangement = Arrangement.spacedBy(MtaaniTokens.SpaceSm),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .then(
                                if (key.isEmpty()) Modifier
                                else Modifier.clickableWithoutRipple {
                                    when (key) {
                                        "⌫" -> onBackspace()
                                        else -> onDigit(key.first())
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key.isNotEmpty()) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationMap() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFFEAE8E2)),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val grid = 48.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color(0xFFD8D5CD), Offset(x, 0f), Offset(x, size.height))
                x += grid
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0xFFD8D5CD), Offset(0f, y), Offset(size.width, y))
                y += grid
            }
            drawCircle(
                color = Color(0xFFC2410C),
                radius = 24.dp.toPx(),
                center = Offset(size.width / 2f, size.height / 2f),
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(size.width / 2f, size.height / 2f),
            )
        }
        OutlinedTextField(
            value = "Juja, Kiambu County",
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(MtaaniTokens.SpaceMd),
            shape = RoundedCornerShape(20.dp),
            singleLine = true,
        )
    }
}

@Composable
private fun LocationTypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Ink else PageBackground,
            contentColor = if (selected) Color.White else Ink,
        ),
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD6D3CC)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PrimaryActionButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink,
            contentColor = Color.White,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall)
    }
}

private fun Modifier.clickableWithoutRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
