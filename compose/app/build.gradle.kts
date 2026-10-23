// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.3.9"

plugins {
    id("lab.android.application") // SDK, Compose, адрес отзывов, подпись — ../build-logic
}

android {
    namespace = "shkurko.lab.compose"
    defaultConfig {
        applicationId = "shkurko.lab.compose"
        // versionCode растёт вместе с версией: 0.1.0 → 100
        versionCode = appVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        versionName = appVersion
    }
}

dependencies {
    implementation(project(":theory-content")) // тексты карточек; механика — shkurko.lab:theory
    implementation("shkurko.lab:shell") // навигация, экраны теории, отзывы — ../lab-kit
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
