package com.mtaani.app.core.auth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object OtpSmsRetrieverState {
    private val _code = MutableStateFlow<String?>(null)
    val code = _code.asStateFlow()

    private val _listening = MutableStateFlow<Boolean?>(null)
    val listening = _listening.asStateFlow()

    fun reset() {
        _code.value = null
        _listening.value = null
    }

    fun setListening(isListening: Boolean) {
        _listening.value = isListening
    }

    fun onSmsReceived(message: String) {
        val code = Regex("(?<!\\d)\\d{6}(?!\\d)").find(message)?.value ?: return
        _code.value = code
        _listening.value = false
    }

    fun clearCode() {
        _code.value = null
    }
}

class OtpSmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SmsRetriever.SMS_RETRIEVED_ACTION) return

        val status = intent.getParcelableExtra(SmsRetriever.EXTRA_STATUS, Status::class.java)
            ?: return
        when (status.statusCode) {
            CommonStatusCodes.SUCCESS -> {
                val message = intent.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE).orEmpty()
                OtpSmsRetrieverState.onSmsReceived(message)
            }

            CommonStatusCodes.TIMEOUT -> OtpSmsRetrieverState.setListening(false)
        }
    }
}
