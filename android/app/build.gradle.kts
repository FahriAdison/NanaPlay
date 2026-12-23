import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.opencloudgaming.buildlogic.WebRtcAudioGuardFactory
import com.opencloudgaming.buildlogic.WebRtcTextureDeliveryFactory
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

androidComponents.onVariants { variant ->
    variant.instrumentation.transformClassesWith(
        WebRtcAudioGuardFactory::class.java,
        InstrumentationScope.ALL,
    ) {}
    variant.instrumentation.transformClassesWith(
        WebRtcTextureDeliveryFactory::class.java,
        InstrumentationScope.ALL,
    ) {}
    variant.instrumentation.setAsmFramesComputationMode(
        FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_METHODS,
    )
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun Sequence<String?>.firstNonBlankOrNull(): String? =
    mapNotNull { value -> value?.trim()?.takeIf { it.isNotEmpty() } }.firstOrNull()

fun gradlePropertyValue(vararg names: String): String? =
    names.asSequence().map { name -> providers.gradleProperty(name).orNull }.firstNonBlankOrNull()

fun localPropertyValue(vararg names: String): String? =
    names.asSequence().map { name -> localProperties.getProperty(name) }.firstNonBlankOrNull()

fun environmentValue(vararg names: String): String? =
    names.asSequence().map { name -> providers.environmentVariable(name).orNull }.firstNonBlankOrNull()

fun firstNonBlankValue(vararg values: String?): String =
    values.asSequence().firstNonBlankOrNull().orEmpty()

fun buildConfigString(value: String): String =
    "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r") + "\""

// Analytics ship DISABLED by default: no PostHog token/host is baked in.
// The distributor configures these via gradle property / env / local.properties
// (posthog.apiKey|posthog.projectToken, posthog.host / POSTHOG_* / local.properties).
// OpenNowAnalytics.setup() already no-ops when the token is blank.
val defaultPostHogProjectToken = ""
val defaultPostHogHost = ""

val postHogProjectToken = firstNonBlankValue(
    gradlePropertyValue("posthog.apiKey", "posthog.projectToken"),
    environmentValue("POSTHOG_API_KEY", "POSTHOG_PROJECT_TOKEN"),
    localPropertyValue("posthog.apiKey", "posthog.projectToken"),
    defaultPostHogProjectToken,
)
val postHogHost = firstNonBlankValue(
    gradlePropertyValue("posthog.host"),
    environmentValue("POSTHOG_HOST"),
    localPropertyValue("posthog.host"),
    defaultPostHogHost,
)
val buildingPlayReleaseBundle = gradle.startParameter.taskNames.any { taskName ->
    taskName.substringAfterLast(":").equals("bundleRelease", ignoreCase = true)
}

android {
    namespace = "com.papahchan.nanaplay"
    compileSdk = 37
    ndkVersion = "29.0.14206865"
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.papahchan.nanaplay"
        minSdk = 23
        targetSdk = 36
        versionCode = 183
        versionName = "1.3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "POSTHOG_PROJECT_TOKEN", buildConfigString(postHogProjectToken))
        buildConfigField("String", "POSTHOG_HOST", buildConfigString(postHogHost))
        buildConfigField("boolean", "APK_UPDATES_SUPPORTED", "true")

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }

    }

    signingConfigs {
        create("nanaplay") {
            // Keystore config via env vars (set in CI secrets / local shell).
            // No hardcoded credentials in source.
            // Lazy by design: a missing env must NOT fail *configuration* (so
            // assembleDebug, lint, or unit tests work on machines without the
            // keystore). A release build that actually signs without env fails
            // at signing time with AGP's own "keystore not found" error.
            val keystorePath = System.getenv("NANAPLAY_KEYSTORE_PATH")
            if (keystorePath.isNullOrBlank()) {
                storeFile = file("missing-nanaplay-keystore.keystore")
            } else {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NANAPLAY_KEYSTORE_PASSWORD")
                    ?: error("NANAPLAY_KEYSTORE_PASSWORD not set")
                keyAlias = System.getenv("NANAPLAY_KEY_ALIAS")
                    ?: error("NANAPLAY_KEY_ALIAS not set")
                keyPassword = System.getenv("NANAPLAY_KEY_PASSWORD")
                    ?: error("NANAPLAY_KEY_PASSWORD not set")
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // Intentionally no signingConfig: AGP falls back to its default
            // debug keystore. The release key is never used for debug builds.
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("nanaplay")
            buildConfigField("boolean", "APK_UPDATES_SUPPORTED", (!buildingPlayReleaseBundle).toString())
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    sourceSets {
        if (buildingPlayReleaseBundle) {
            getByName("release").manifest.srcFile("src/playBundle/AndroidManifest.xml")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
            )
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.06.00"))
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.06.00"))

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.browser:browser:1.10.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core:1.19.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.media3:media3-common:1.10.1")
    implementation("androidx.media3:media3-exoplayer:1.10.1")
    implementation("androidx.media3:media3-ui:1.10.1")
    implementation("androidx.work:work-runtime:2.11.2")

    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")

    implementation("com.squareup.okhttp3:logging-interceptor:5.4.0")
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:5.4.0")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("io.github.webrtc-sdk:android:144.7559.09")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta4")
    implementation("com.posthog:posthog-android:3.51.2")
    // Encrypted storage for auth tokens (Android Keystore). 1.1.0-alpha06 is
    // needed for the MasterKey.Builder API (absent from 1.0.0); the code
    // keeps a plaintext fallback if Keystore is unavailable on device.
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
