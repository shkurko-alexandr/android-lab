// Каркас приложения курса: стек экранов, маршруты теории, шторка отзывов, диалог имени, общие сервисы.
// Курс даёт только свой контент, главный экран и свои маршруты (например, уроки).
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.kit.shell"
}

dependencies {
    api(project(":theory"))
    api(project(":feedback"))
    api(project(":updater"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
}
