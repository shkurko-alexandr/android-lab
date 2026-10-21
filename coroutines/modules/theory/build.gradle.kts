// Теория (темы и карточки) и Best practices. От уроков не зависит:
// названия уроков и прогресс чтения передаются в экраны параметрами из :app.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.theory"
}

dependencies {
    api(project(":core-design-system"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
}
