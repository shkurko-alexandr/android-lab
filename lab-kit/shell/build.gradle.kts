// Каркас приложения курса: стек экранов, маршруты теории, шторка отзывов, диалог имени, общие сервисы.
// Курс даёт только свой контент, главный экран и свои маршруты (например, уроки).
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
    id("org.jetbrains.kotlin.plugin.serialization") // маршруты — ключи Navigation 3
}

android {
    namespace = "shkurko.lab.kit.shell"
    // UI-тест поворота со шторкой отзыва (src/androidTest) — на эмуляторе: ./gradlew :lab-kit:shell:connectedDebugAndroidTest
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    api(project(":theory"))
    api(project(":feedback"))
    implementation(project(":updater"))
    implementation(project(":config"))
    api(libs.androidx.navigation3.runtime) // Route — NavKey: курс рисует свои экраны по маршрутам
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3) // своя ViewModel у каждого экрана в стеке
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
