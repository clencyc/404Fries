import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val supabaseUrl = localProperties.getProperty("supabase.url")
    ?: error("Missing supabase.url in local.properties")
val supabaseKey = localProperties.getProperty("supabase.key")
    ?: error("Missing supabase.key in local.properties")
val revenueCatTestApiKey = localProperties.getProperty("revenuecat.test.api.key")
    ?: "test_FwKnuJISiiqsvhVqUaYjwNoHmnc"
val revenueCatGoogleApiKey = localProperties.getProperty("revenuecat.google.api.key").orEmpty()

android {
    namespace = "com.mtaani.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.mtaani.app"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$supabaseKey\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "REVENUECAT_API_KEY", "\"$revenueCatTestApiKey\"")
        }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "REVENUECAT_API_KEY", "\"$revenueCatGoogleApiKey\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("io.github.jan-tennert.supabase:supabase-kt:3.2.6")
    implementation("io.github.jan-tennert.supabase:auth-kt:3.2.6")
    implementation("io.github.jan-tennert.supabase:postgrest-kt:3.2.6")
    implementation("io.github.jan-tennert.supabase:storage-kt:3.2.6")
    implementation("io.ktor:ktor-client-okhttp:3.3.1")
    implementation("com.google.android.gms:play-services-auth-api-phone:18.2.0")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("androidx.compose.material:material-icons-core")
    implementation("com.revenuecat.purchases:purchases:9.11.0")
    implementation("com.revenuecat.purchases:purchases-ui:9.11.0")
    implementation(libs.koin.android)
    implementation("io.insert-koin:koin-androidx-compose:4.1.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.text)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

val validateRevenueCatReleaseKey = tasks.register("validateRevenueCatReleaseKey") {
    doLast {
        check(revenueCatGoogleApiKey.startsWith("goog_")) {
            "Set revenuecat.google.api.key to the Google Play public SDK key in local.properties before building a release."
        }
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild") {
        dependsOn(validateRevenueCatReleaseKey)
    }
}