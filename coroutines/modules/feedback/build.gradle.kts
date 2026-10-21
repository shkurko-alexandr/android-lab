// Обратная связь по карточкам: локальная очередь отзывов, отправка в Google Sheets, экспорт в CSV.
// От теории и уроков не зависит — связывает всё :app.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.feedback"
}

dependencies {
    api(project(":core-design-system"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
