plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
}

android {
    namespace = "com.example"
    compileSdk { version = release(37) { minorApiLevel = 0 } }

    defaultConfig {
        applicationId = "com.aistudio.dreamcity.customer"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isCrunchPngs = false
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "${rootDir}/app/proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("src/main/AndroidManifest.xml")
            kotlin.directories.add("../app/src/main/java")
            res.directories.add("../app/src/main/res")
            assets.directories.add("../app/src/main/assets")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
}

// Read all canonical Firebase config values from app/google-services.json
// so FirebaseInitProvider initializes FirebaseApp cleanly in this standalone APK
// without hardcoding any credentials in source code.
run {
    val gsFile = file("${rootDir}/app/google-services.json")
    val text = if (gsFile.exists()) gsFile.readText() else ""
    fun extract(pattern: String): String =
        Regex(pattern).find(text)?.groupValues?.get(1).orEmpty()

    val webClientId = extract(""""client_id"\s*:\s*"([^"]+)"\s*,\s*"client_type"\s*:\s*3""")
    val projectNumber = extract(""""project_number"\s*:\s*"([^"]+)"""")
    val projectId = extract(""""project_id"\s*:\s*"([^"]+)"""")
    val storageBucket = extract(""""storage_bucket"\s*:\s*"([^"]+)"""")
    val apiKey = extract(""""current_key"\s*:\s*"([^"]+)"""")
    val mobileSdkAppId = extract(""""mobilesdk_app_id"\s*:\s*"([^"]+)"""")

    android.defaultConfig.resValue("string", "default_web_client_id", webClientId)
    if (mobileSdkAppId.isNotEmpty()) {
        android.defaultConfig.resValue("string", "google_app_id", mobileSdkAppId)
    }
    if (apiKey.isNotEmpty()) {
        android.defaultConfig.resValue("string", "google_api_key", apiKey)
        android.defaultConfig.resValue("string", "google_crash_reporting_api_key", apiKey)
    }
    if (projectNumber.isNotEmpty()) {
        android.defaultConfig.resValue("string", "gcm_defaultSenderId", projectNumber)
    }
    if (storageBucket.isNotEmpty()) {
        android.defaultConfig.resValue("string", "google_storage_bucket", storageBucket)
    }
    if (projectId.isNotEmpty()) {
        android.defaultConfig.resValue("string", "project_id", projectId)
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    exclude(
        "**/StaffActivity.kt",
        "**/AdminActivity.kt",
        "**/AccessControlScreens.kt",
        "**/AdminSettingsReportsScreens.kt",
        "**/CashierAndDriverScreens.kt",
        "**/StaffPortalAndKitchenScreens.kt"
    )
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.firebase.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.osmdroid.android)
    debugImplementation(libs.androidx.compose.ui.tooling)
    "ksp"(libs.androidx.room.compiler)
}
