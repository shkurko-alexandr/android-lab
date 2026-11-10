// Модуль на чистом Kotlin (JVM, без Android): логика без UI и Context — разбор, правила, сеть.
// Android-модули подключают его как обычную зависимость. Проверки — те же: detekt, Lint, JUnit 5.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("com.android.lint") // Android Lint и для JVM-модулей: ./gradlew lint
    id("lab.quality")
}

java {
    sourceCompatibility = LabConfig.JAVA
    targetCompatibility = LabConfig.JAVA
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.fromTarget(LabConfig.JAVA.toString())) }
}

lint {
    warningsAsErrors = true
    abortOnError = true
    checkTestSources = true // тесты — те же ворота, что и код
    disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
}

junit5()

// Та же команда, что у Android-модулей: ./gradlew testDebugUnitTest курса запускает тесты всех модулей
tasks.register("testDebugUnitTest") {
    description = "Unit-тесты модуля (псевдоним test — для единой команды курса)."
    dependsOn("test")
}
