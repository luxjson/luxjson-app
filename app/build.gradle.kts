import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val nativeLocalProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun nativeBuildConfig(name: String): String {
    val value = System.getenv("EXPO_PUBLIC_$name")
        ?: System.getenv(name)
        ?: providers.gradleProperty(name).orNull
        ?: nativeLocalProperties.getProperty(name)
        ?: ""
    val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
    return "\"$escaped\""
}

fun nativeBuildSetting(name: String): String =
    System.getenv(name)
        ?: providers.gradleProperty(name).orNull
        ?: nativeLocalProperties.getProperty(name).orEmpty()

val releaseStoreFilePath = nativeBuildSetting("LUXJSON_ANDROID_STORE_FILE")
val releaseStorePassword = nativeBuildSetting("LUXJSON_ANDROID_STORE_PASSWORD")
val releaseKeyAlias = nativeBuildSetting("LUXJSON_ANDROID_KEY_ALIAS")
val releaseKeyPassword = nativeBuildSetting("LUXJSON_ANDROID_KEY_PASSWORD")
val releaseSigningInputs = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
)
val hasAnyReleaseSigningInput = releaseSigningInputs.any(String::isNotBlank)
val hasAllReleaseSigningInputs = releaseSigningInputs.all(String::isNotBlank)

if (hasAnyReleaseSigningInput && !hasAllReleaseSigningInputs) {
    throw GradleException(
        "Release signing is partially configured. Provide all four LUXJSON_ANDROID_* signing values."
    )
}

val releaseSigningConfigured = hasAllReleaseSigningInputs
val releaseStoreFile = if (releaseSigningConfigured) rootProject.file(releaseStoreFilePath) else null
if (releaseStoreFile != null && !releaseStoreFile.isFile) {
    throw GradleException("LUXJSON_ANDROID_STORE_FILE does not point to an existing keystore file.")
}
if (!releaseSigningConfigured) {
    logger.warn("Release signing is not configured; assembleRelease will produce an unsigned APK for build verification only.")
}

android {
    namespace = "com.luxjson"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.luxjson"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", "\"https://api.luxjson.is-a.dev/api\"")
        buildConfigField("String", "EMAILJS_SERVICE_ID", nativeBuildConfig("EMAILJS_SERVICE_ID"))
        buildConfigField("String", "EMAILJS_TEMPLATE_ID", nativeBuildConfig("EMAILJS_TEMPLATE_ID"))
        buildConfigField("String", "EMAILJS_PUBLIC_KEY", nativeBuildConfig("EMAILJS_PUBLIC_KEY"))
        buildConfigField("String", "SUPPORT_PIX_KEY", nativeBuildConfig("PIX_KEY"))
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("production") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/AL2.0", "/META-INF/LGPL2.1", "/META-INF/DEPENDENCIES")
        }
    }

    buildTypes {
        debug { isMinifyEnabled = false }
        release {
            isMinifyEnabled = true
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("production")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
