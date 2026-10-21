// Механика теории: разделы → темы → карточки, поиск, прогресс чтения. Контента здесь нет —
// курс собирает свою Theory и передаёт её в экраны; названия уроков — тоже параметрами.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.kit.theory"
}

dependencies {
    api(project(":design-system"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
}
