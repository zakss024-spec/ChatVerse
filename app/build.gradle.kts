plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

val chatVersePostHogApiKey = providers.gradleProperty("CHATVERSE_POSTHOG_API_KEY")
    .orElse(providers.environmentVariable("CHATVERSE_POSTHOG_API_KEY"))
    .getOrElse("")
val chatVersePostHogHost = providers.gradleProperty("CHATVERSE_POSTHOG_HOST")
    .orElse(providers.environmentVariable("CHATVERSE_POSTHOG_HOST"))
    .getOrElse("")
// Release builds override these with -PCHATVERSE_VERSION_CODE / -PCHATVERSE_VERSION_NAME.
val chatVerseVersionCode = providers.gradleProperty("CHATVERSE_VERSION_CODE").getOrElse("1").toInt()
val chatVerseVersionName = providers.gradleProperty("CHATVERSE_VERSION_NAME").getOrElse("0.1.0")
// Signing material is only read from the environment; never commit a keystore or passwords.
val chatVerseKeystorePath = providers.environmentVariable("CHATVERSE_KEYSTORE_PATH").orNull

android {
    namespace = "com.chatverse.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.chatverse.app"
        minSdk = 26
        targetSdk = 35
        versionCode = chatVerseVersionCode
        versionName = chatVerseVersionName

        buildConfigField("String", "SUPABASE_URL", "\"https://mpwlhlvxvvplzjtgasic.supabase.co\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"sb_publishable_6QT8b1Ji75OaDQ9XCIiN7g_i1JHiZuC\"")
        buildConfigField("String", "POSTHOG_API_KEY", "\"$chatVersePostHogApiKey\"")
        buildConfigField("String", "POSTHOG_HOST", "\"$chatVersePostHogHost\"")
    }

    signingConfigs {
        if (chatVerseKeystorePath != null) {
            create("release") {
                storeFile = file(chatVerseKeystorePath)
                storePassword = providers.environmentVariable("CHATVERSE_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.environmentVariable("CHATVERSE_KEY_ALIAS").orNull
                keyPassword = providers.environmentVariable("CHATVERSE_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Real phones are ARM. x86 / x86_64 are only emulators and Chromebooks and add ~67 MB to the APK.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            if (chatVerseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += "-Xcontext-parameters"
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    // Explicit Compose stack for Liquid Glass: gestures/layout, motion, and graphics layers.
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.posthog:posthog-android:3.+")
    // Managed WebRTC media engine for voice and video calls.
    implementation("io.livekit:livekit-android:2.30.0")
    // Background blur / virtual background for video calls and live streams (ML Kit selfie segmentation + CameraX).
    implementation("io.livekit:livekit-android-camerax:2.30.0")
    implementation("io.livekit:livekit-android-track-processors:2.30.0")
    // In-app camera for Foto Live (3 s clip in the best quality the phone offers).
    val cameraxVersion = "1.4.1"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-video:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
