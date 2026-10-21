// Convention-плагины: общая настройка Gradle-модулей всех курсов (SDK, Java, Compose, JUnit 5, ktlint).
// Подключается в курсе через pluginManagement { includeBuild("../build-logic") }.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "build-logic"
include(":convention")
