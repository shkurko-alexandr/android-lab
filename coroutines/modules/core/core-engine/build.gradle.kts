// Движок визуализации: Tracer (запись событий корутин), модель опытов и урока, ExperimentRunner,
// таймлайн, лог и общий экран урока. Для изучения корутин не обязателен — это «лабораторное оборудование».
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.core.engine"
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

coroutinesTestOptIn() // runTest, runCurrent — экспериментальный API тестов корутин

dependencies {
    // api: уроки используют и тему, и корутины напрямую
    api("shkurko.lab:design-system")
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.android)
    // api: опыты темы lifecycle берут Lifecycle и repeatOnLifecycle
    api(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.kotlinx.coroutines.test)
}
