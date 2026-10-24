// Уроки: в каждом lNN_* — что изучаем (Xxx.kt), опыты (XxxExperiments.kt), подставки (XxxSupport.kt) и README;
// тесты — в src/test.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.lessons"
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Исходники уроков — ещё и в assets: вкладка «Код» показывает тела опытов из *Experiments.kt (ExperimentCode)
androidComponents {
    onVariants { variant -> variant.sources.assets?.addStaticSourceDirectory("src/main/kotlin") }
}

dependencies {
    api(project(":core-engine"))

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
