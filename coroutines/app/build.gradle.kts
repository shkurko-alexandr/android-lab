// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.42.2"

plugins {
    id("lab.android.application") // SDK, Compose, отзывы, подпись, каркас shell — ../build-logic
}

junit5() // LessonPlanTest: план уроков сверяется с теорией и опытами — их видит только приложение

android {
    namespace = "shkurko.lab.coroutines.app"
    defaultConfig {
        applicationId = "shkurko.lab.coroutines"
        labVersion(appVersion)
    }
}

dependencies {
    implementation(project(":experiments"))
    implementation(project(":theory-content")) // тексты карточек; механика — shkurko.lab:theory через api
    testImplementation("shkurko.lab:theory-testing") // свои карточки уроков — по правилам карточек теории
    testImplementation(project(":code-extractor")) // LessonConceptsTest: понятия в коде опытов на вкладке «Код»
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
}
