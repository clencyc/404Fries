package com.mtaani.app

import android.app.Application
import com.mtaani.app.BuildConfig
import com.mtaani.app.core.di.appModule
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MtaaniApp : Application() {
    override fun onCreate() {
        super.onCreate()
        check(BuildConfig.REVENUECAT_API_KEY.isNotBlank()) {
            "RevenueCat API key is missing for this build."
        }
        Purchases.logLevel = if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.INFO
        Purchases.configure(
            PurchasesConfiguration.Builder(this, BuildConfig.REVENUECAT_API_KEY).build(),
        )
        startKoin {
            androidContext(this@MtaaniApp)
            modules(appModule)
        }
    }
}