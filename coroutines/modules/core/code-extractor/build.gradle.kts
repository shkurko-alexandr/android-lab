// Код опытов для вкладки «Код» — при сборке, а не в приложении: разбирает *Experiments.kt урока и пишет готовый
// код каждого опыта в assets (задача extractExperimentCode в :lessons). Обычная JVM, без Android.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") // версия — из ../build-logic
    id("lab.quality")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

junit5()
