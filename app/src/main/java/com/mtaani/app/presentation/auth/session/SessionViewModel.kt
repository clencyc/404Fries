package com.mtaani.app.presentation.auth.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SessionViewModel(
    supabaseClient: SupabaseClient,
) : ViewModel(){
    val sessionStatus = supabaseClient.auth.sessionStatus

    val isLoading = sessionStatus
        .map { status -> status is SessionStatus.Initializing }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true
        )
}