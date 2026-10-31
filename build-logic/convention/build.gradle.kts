// Плагины в src/main/kotlin/*.gradle.kts — обычные build-скрипты, которые модули подключают по id:
// lab.android.library.gradle.kts → plugins { id("lab.android.library") }.
plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.android.gradlePlugin)
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.kotlin.serializationPlugin) // @Serializable маршруты Navigation 3 (lab-kit/shell)
    implementation(libs.compose.gradlePlugin)
    implementation(libs.spotless.gradlePlugin)
    implementation(libs.detekt.gradlePlugin)
    implementation(libs.kover.gradlePlugin)
}
