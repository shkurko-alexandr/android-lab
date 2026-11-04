// Код опытов для вкладки «Код» — при сборке, а не в приложении: разбирает *Experiments.kt урока и пишет готовый
// код каждого опыта в assets (задача extractExperimentCode в :experiments). Обычная JVM, без Android.
plugins {
    id("lab.kotlin.library") // Kotlin/JVM, detekt, Lint, JUnit 5 — ../build-logic
}
