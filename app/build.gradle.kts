// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.10.2"

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "shkurko.lab.coroutines"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "shkurko.lab.coroutines"
        minSdk = 26
        targetSdk = 37
        // versionCode растёт вместе с версией: 0.10.2 → 1002
        versionCode = appVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        versionName = appVersion
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.VERSION_NAME — версия на главном экране
    }
}

dependencies {
    implementation(project(":core-design-system")) // тема Material 3 + Compose (через api)
    implementation(project(":core-engine")) // экран урока
    implementation(project(":lessons"))
    implementation(project(":theory"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
