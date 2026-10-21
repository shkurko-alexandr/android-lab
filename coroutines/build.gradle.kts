plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.spotless)
}

// Форматирование: ./gradlew spotlessApply — поправить, ./gradlew spotlessCheck — проверить.
// Правила — в .editorconfig.
spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    val editorConfig = rootProject.file(".editorconfig")
    // Номера уроков в пакетах и файлах (l01_suspend, L01_Continuation.kt) — соглашение проекта.
    // Отключаем здесь: «ktlint_standard_* = disabled» из .editorconfig Spotless не применяет.
    val disabledRules = mapOf(
        "ktlint_standard_package-name" to "disabled",
        "ktlint_standard_filename" to "disabled",
    )
    kotlin {
        target("**/src/**/*.kt")
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig).editorConfigOverride(disabledRules)
    }
    kotlinGradle {
        target("*.gradle.kts", "**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig).editorConfigOverride(disabledRules)
    }
}
