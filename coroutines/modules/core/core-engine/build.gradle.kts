// Движок визуализации: Tracer (запись событий корутин), модель урока, LessonRunner,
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

dependencies {
    // api: уроки используют и тему, и корутины напрямую
    api(project(":core-design-system"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.kotlinx.coroutines.test)
}
