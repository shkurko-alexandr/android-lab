// Форматирование: ./gradlew spotlessApply — поправить, ./gradlew spotlessCheck — проверить.
// Подключается в корневом build.gradle.kts курса; правила — в .editorconfig в корне репозитория.
plugins {
    id("com.diffplug.spotless")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val ktlintVersion = libs.findVersion("ktlint").get().requiredVersion
val editorConfig = rootProject.file("../.editorconfig")
// Номера уроков в пакетах и файлах (l01_suspend, L01_Continuation.kt) — соглашение проекта.
// Неиспользуемые импорты стиль android_studio сам не ловит — включаем.
// Правила задаём здесь: «ktlint_standard_* = …» из .editorconfig Spotless не применяет.
val disabledRules = mapOf(
    "ktlint_standard_package-name" to "disabled",
    "ktlint_standard_filename" to "disabled",
    "ktlint_standard_no-unused-imports" to "enabled",
)

// Файлы — через fileTree: он не заходит в build/ и .gradle/. Glob «**/*.kt» с targetExclude их всё равно
// обходил и падал, если в это время тесты писали в build/intermediates.
fun sources(pattern: String) = fileTree(projectDir) {
    include(pattern)
    exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**")
}

spotless {
    kotlin {
        target(sources("**/src/**/*.kt"))
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig).editorConfigOverride(disabledRules)
    }
    kotlinGradle {
        target(sources("**/*.gradle.kts"))
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig).editorConfigOverride(disabledRules)
    }
}
