// Уроки: в каждом lNN_* — ЛОГИКА + СЦЕНАРИИ (XxxLesson.kt) и README; тесты — в src/test.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.lessons"
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    api(project(":core-engine"))

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
