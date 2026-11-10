// Качество кода: ./gradlew detekt — правила docs/code/KOTLIN.md и пороги сложности (build/reports/detekt); находка
// валит задачу, перед пушем проверяет tools/check.sh (хук .githooks/pre-push);
// ./gradlew koverXmlReportDebug — покрытие unit-тестами (build/reports/kover).
// Правила и пороги — ../build-logic/detekt.yml.
plugins {
    id("dev.detekt")
    id("org.jetbrains.kotlinx.kover")
}

detekt {
    buildUponDefaultConfig.set(true)
    ignoreFailures.set(false)
    config.setFrom(rootProject.file("../build-logic/detekt.yml"))
    source.setFrom("src/main/kotlin") // метрики — по коду приложения, тесты не считаем
}

// Тесты — свой набор правил (../build-logic/detekt-test.yml): Android — detektDebugUnitTest, JVM — detektTest
tasks.withType<dev.detekt.gradle.Detekt>()
    .matching { it.name == "detektDebugUnitTest" || it.name == "detektTest" }
    .configureEach {
        buildUponDefaultConfig.set(false)
        config.setFrom(rootProject.file("../build-logic/detekt-test.yml"))
    }

kotlinWarningsAsErrors()

// Правила Compose (порядок параметров, modifier, состояние) — https://mrmans0n.github.io/compose-rules
dependencies {
    "detektPlugins"(versionCatalogs.named("libs").findLibrary("compose-rules-detekt").get())
}
