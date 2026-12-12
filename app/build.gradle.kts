plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Push needs the Firebase project's config. Without it the app still builds and runs;
// it just never registers a device, and the server emails and texts instead.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
} else {
    logger.warn("app/google-services.json is missing — building without push notifications.")
}

fun apiBaseUrl(buildType: String): String =
    (project.findProperty("fundaza.apiBaseUrl.$buildType") as String?)
        ?: error("Set fundaza.apiBaseUrl.$buildType in gradle.properties")

fun siteBaseUrl(buildType: String): String = apiBaseUrl(buildType).trimEnd('/')

android {
    namespace = "africa.fundaza.customer"
    compileSdk = 36

    defaultConfig {
        applicationId = "africa.fundaza.customer"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrl("debug")}\"")
            buildConfigField("String", "SITE_BASE_URL", "\"${siteBaseUrl("debug")}\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrl("release")}\"")
            buildConfigField("String", "SITE_BASE_URL", "\"${siteBaseUrl("release")}\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
        compilerOptions { optIn.add("kotlin.time.ExperimentalTime") }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.koin.android)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.sumsub.mobile.sdk)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
}
