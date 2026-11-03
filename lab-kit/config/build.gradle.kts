// Конфиг курса на Google Диске: параметры, которые можно поменять у уже раздаваемых версий
// (откуда брать обновления), и чтение публичных папок Диска — его же использует автообновление.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
    id("org.jetbrains.kotlin.plugin.serialization") // config.json → CourseConfig
}

android {
    namespace = "shkurko.lab.kit.config"
}

dependencies {
    // UI в модуле нет, но lab.android.library включает Compose Compiler, а ему нужен runtime
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}
