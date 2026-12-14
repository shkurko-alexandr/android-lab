// Автообновление: проверить папку курса на Google Диске, скачать новую сборку и попросить её установить.
// Правила (разбор метаданных, «пора проверять», «новее ли») — обычный Kotlin с unit-тестами.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.kit.updater"
}

dependencies {
    api(project(":design-system"))
    implementation(project(":config")) // DriveFolder, httpGet
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
