package com.mtaani.app

import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.mtaani.app.core.auth.OtpSmsBroadcastReceiver
import com.mtaani.app.core.designsystem.MtaaniTheme
import com.mtaani.app.core.navigation.AppNavHost
import com.mtaani.app.presentation.auth.session.SessionViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel


class MainActivity
    : ComponentActivity() {
    private val supabaseClient: SupabaseClient by inject()
    private val sessionViewModel: SessionViewModel by viewModel()
    private val otpSmsReceiver = OtpSmsBroadcastReceiver()
    private var otpSmsReceiverRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            sessionViewModel.isLoading.value
        }
        super.onCreate(savedInstanceState)
        ContextCompat.registerReceiver(
            this,
            otpSmsReceiver,
            IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION),
            SmsRetriever.SEND_PERMISSION,
            null,
            ContextCompat.RECEIVER_EXPORTED,
        )
        otpSmsReceiverRegistered = true
        enableEdgeToEdge()
        setContent {
            MtaaniTheme {
                AppNavHost(
                    sessionStatus = sessionViewModel.sessionStatus,
                )
            }
        }
    }

    override fun onDestroy() {
        if (otpSmsReceiverRegistered) {
            unregisterReceiver(otpSmsReceiver)
            otpSmsReceiverRegistered = false
        }
        super.onDestroy()
    }
}
