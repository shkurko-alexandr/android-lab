pluginManagement {
    // convention-плагины lab.* — общая настройка модулей (../build-logic)
    includeBuild("../build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    // один каталог версий на все курсы — в корне репозитория
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "ComposeLab"

// Общие библиотеки (дизайн-система, механика теории, отзывы, каркас приложения) — ../lab-kit
apply(from = "../build-logic/lab-kit-sdk.settings.gradle.kts") // SDK для lab-kit
includeBuild("../lab-kit")
include(":app") // Android-приложение: главный экран и маршруты курса

// Модули лежат в modules/, имя модуля в Gradle — короткое
includeModule(":theory-content", "modules/theory") // теория курса: тексты карточек и список разделов

fun includeModule(path: String, dir: String) {
    include(path)
    project(path).projectDir = file(dir)
}
