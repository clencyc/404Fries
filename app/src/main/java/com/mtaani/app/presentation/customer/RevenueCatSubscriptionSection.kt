package com.mtaani.app.presentation.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.interfaces.LogInCallback
import com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback
import com.revenuecat.purchases.ui.revenuecatui.customercenter.CustomerCenter
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import org.koin.compose.koinInject

private const val MTAANI_PRO_ENTITLEMENT = "mtaani_pro"
private const val MTAANI_PREMIUM_ENTITLEMENT = "mtaani_premium"

@Composable
fun RevenueCatSubscriptionSection() {
    val supabase: SupabaseClient = koinInject()
    var customerInfo by remember { mutableStateOf<CustomerInfo?>(null) }
    var showCustomerCenter by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun applyCustomerInfo(info: CustomerInfo) {
        customerInfo = info
        isLoading = false
    }

    fun refreshCustomerInfo() {
        isLoading = true
        Purchases.sharedInstance.getCustomerInfo(object : ReceiveCustomerInfoCallback {
            override fun onReceived(customerInfo: CustomerInfo) {
                applyCustomerInfo(customerInfo)
                errorMessage = null
            }

            override fun onError(error: PurchasesError) {
                errorMessage = error.message
                isLoading = false
            }
        })
    }

    LaunchedEffect(supabase) {
        try {
            val user = supabase.auth.retrieveUserForCurrentSession()
            val purchases = Purchases.sharedInstance
            if (purchases.appUserID == user.id) {
                refreshCustomerInfo()
            } else {
                purchases.logIn(user.id, object : LogInCallback {
                    override fun onReceived(customerInfo: CustomerInfo, created: Boolean) {
                        applyCustomerInfo(customerInfo)
                        errorMessage = null
                    }

                    override fun onError(error: PurchasesError) {
                        errorMessage = error.message
                        isLoading = false
                    }
                })
            }
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "Could not load subscription details."
            isLoading = false
        }
    }

    if (showCustomerCenter) {
        CustomerCenter(
            modifier = Modifier.fillMaxSize(),
            onDismiss = {
                showCustomerCenter = false
                refreshCustomerInfo()
            },
        )
        return
    }

    val hasMtaaniPro = customerInfo
        ?.entitlements
        ?.active
        ?.containsKey(MTAANI_PRO_ENTITLEMENT) == true
    val hasMtaaniPremium = customerInfo
        ?.entitlements
        ?.active
        ?.containsKey(MTAANI_PREMIUM_ENTITLEMENT) == true

    Column(
        Modifier.fillMaxWidth().padding(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Subscriptions", color = Color(0xFF141414), style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                isLoading -> "Checking your subscription…"
                hasMtaaniPremium -> "Your subscription is active."
                hasMtaaniPro -> "Your subscription is active."
                else -> "No active subscription."
            },
            color = Color(0xFF6B6B66),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (hasMtaaniPro || hasMtaaniPremium) {
            SubscriptionAction("Manage subscription") {
                showCustomerCenter = true
            }
        }
        SubscriptionAction("Restore purchases") {
            isLoading = true
            Purchases.sharedInstance.restorePurchases(object : ReceiveCustomerInfoCallback {
                override fun onReceived(customerInfo: CustomerInfo) {
                    applyCustomerInfo(customerInfo)
                    errorMessage = if (
                        customerInfo.entitlements.active.containsKey(MTAANI_PRO_ENTITLEMENT)
                    ) {
                        null
                    } else {
                        "No active Mtaani Pro purchase was found."
                    }
                }

                override fun onError(error: PurchasesError) {
                    errorMessage = error.message
                    isLoading = false
                }
            })
        }
        errorMessage?.let {
            Text(it, color = Color(0xFFC2410C), style = MaterialTheme.typography.bodyMedium)
        }
    }

}

@Composable
private fun SubscriptionAction(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF141414)),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

