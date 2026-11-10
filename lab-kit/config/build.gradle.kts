// Конфиг курса на Google Диске: параметры, которые можно поменять у уже раздаваемых версий
// (откуда брать обновления), и чтение публичных папок Диска — его же использует автообновление.
plugins {
    id("lab.kotlin.library") // Kotlin/JVM, detekt, Lint, JUnit 5 — ../build-logic
    id("org.jetbrains.kotlin.plugin.serialization") // config.json → CourseConfig
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
}
