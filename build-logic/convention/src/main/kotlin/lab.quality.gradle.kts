// Метрики кода для /tech-review (режим arch) и замера импакта уборки — только отчёты, сборку не валят:
// ./gradlew detekt — сложность функций, длинные функции, неиспользуемое (build/reports/detekt);
// ./gradlew koverXmlReportDebug — покрытие unit-тестами (build/reports/kover).
// Правила и пороги — ../build-logic/detekt.yml.
plugins {
    id("dev.detekt")
    id("org.jetbrains.kotlinx.kover")
}

detekt {
    buildUponDefaultConfig.set(true)
    ignoreFailures.set(true)
    config.setFrom(rootProject.file("../build-logic/detekt.yml"))
    source.setFrom("src/main/kotlin") // метрики — по коду приложения, тесты не считаем
}
