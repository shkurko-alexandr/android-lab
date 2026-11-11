// Уроки · Beta: лента урока из карточек теории и опытов. Пакеты: model — урок, шаги, модуль, граф понятий (без
// Compose), content — уроки курса по модулям и словарь понятий, ui — экраны. Правила — ../docs/product/content/LESSONS.md.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.lessons"
}

coroutinesTestOptIn() // setMain — экспериментальный API тестов корутин

dependencies {
    api(project(":experiments")) // опыты урока — из тем опытов
    implementation(project(":theory-content")) // карточки теории в ленте
    implementation("shkurko.lab:shell") // LabShellScope, отзывы, маршруты
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation("shkurko.lab:theory-testing") // свои карточки уроков — по правилам карточек теории
    testImplementation(project(":code-extractor")) // LessonConceptsTest: понятия в коде опытов на вкладке «Код»
    testImplementation(libs.kotlinx.coroutines.test) // LessonTextTest: Main телефона для лога опытов
}
