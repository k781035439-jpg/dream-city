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
        versionCode = 4
        versionName = "1.3"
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

// Parse app/google-services.json structurally and select the EXACT client block
// matching this module's applicationId so Firebase Auth & Google Sign-In work reliably.
run {
    val targetPkg = android.defaultConfig.applicationId.orEmpty()
    val gsFile = file("${rootDir}/app/google-services.json")
    val parsed = if (gsFile.exists()) {
        groovy.json.JsonSlurper().parse(gsFile) as? Map<*, *>
    } else null

    val projectInfo = parsed?.get("project_info") as? Map<*, *>
    val projectNumber = projectInfo?.get("project_number")?.toString().orEmpty()
    val projectId = projectInfo?.get("project_id")?.toString().orEmpty()
    val storageBucket = projectInfo?.get("storage_bucket")?.toString().orEmpty()

    @Suppress("UNCHECKED_CAST")
    val clients = (parsed?.get("client") as? List<Map<*, *>>).orEmpty()
    val matchedClient = clients.firstOrNull { client ->
        val info = client["client_info"] as? Map<*, *>
        val androidInfo = info?.get("android_client_info") as? Map<*, *>
        androidInfo?.get("package_name")?.toString() == targetPkg
    } ?: clients.firstOrNull()

    val clientInfo = matchedClient?.get("client_info") as? Map<*, *>
    val mobileSdkAppId = clientInfo?.get("mobilesdk_app_id")?.toString().orEmpty()

    @Suppress("UNCHECKED_CAST")
    val apiKeys = (matchedClient?.get("api_key") as? List<Map<*, *>>).orEmpty()
    val apiKey = apiKeys.firstOrNull()?.get("current_key")?.toString().orEmpty()

    @Suppress("UNCHECKED_CAST")
    val oauthClients = (matchedClient?.get("oauth_client") as? List<Map<*, *>>).orEmpty()
    val webClientId = oauthClients.firstOrNull { (it["client_type"] as? Number)?.toInt() == 3 }
        ?.get("client_id")?.toString().orEmpty()

    if (mobileSdkAppId.isEmpty() || webClientId.isEmpty()) {
        logger.warn("[$targetPkg] Missing Firebase config in app/google-services.json (appId=${mobileSdkAppId.isNotEmpty()}, webClientId=${webClientId.isNotEmpty()})")
    }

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
