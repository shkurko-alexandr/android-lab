// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.13.0"

plugins {
    id("lab.android.application") // SDK, Compose, адрес отзывов, подпись — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines"
    defaultConfig {
        applicationId = "shkurko.lab.coroutines"
        // versionCode растёт вместе с версией: 0.10.2 → 1002
        versionCode = appVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        versionName = appVersion
    }
}

dependencies {
    implementation("shkurko.lab:design-system") // тема Material 3 + Compose (через api)
    implementation(project(":core-engine")) // экран урока
    implementation(project(":lessons"))
    implementation(project(":theory-content")) // тексты карточек; механика — shkurko.lab:theory через api
    implementation("shkurko.lab:shell") // навигация, экраны теории, отзывы — ../lab-kit
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
