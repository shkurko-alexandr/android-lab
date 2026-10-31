// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.3.19"

plugins {
    id("lab.android.application") // SDK, Compose, отзывы, подпись, каркас shell — ../build-logic
}

android {
    namespace = "shkurko.lab.compose.app"
    defaultConfig {
        applicationId = "shkurko.lab.compose"
        labVersion(appVersion)
    }
}

dependencies {
    implementation(project(":theory-content")) // тексты карточек; механика — shkurko.lab:theory
}
