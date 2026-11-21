package com.mtaani.app.core.di

import com.mtaani.app.BuildConfig
import com.mtaani.app.presentation.auth.session.SessionViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

object SupabaseProvider {
    fun create(): SupabaseClient =
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY,
        ) {
            install(Auth) {
                autoLoadFromStorage = true
                autoSaveToStorage = true
                alwaysAutoRefresh = true
            }
            install(Postgrest)
            install(Storage)
        }
}

val appModule = module {

    single<SupabaseClient> { SupabaseProvider.create() }
    viewModel {
        SessionViewModel(get())
    }
}
