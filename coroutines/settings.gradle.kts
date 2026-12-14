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

rootProject.name = "CoroutineLab"

// Общие библиотеки (дизайн-система, механика теории, отзывы) — ../lab-kit, координаты shkurko.lab:<модуль>
apply(from = "../build-logic/lab-kit-sdk.settings.gradle.kts") // SDK для lab-kit
includeBuild("../lab-kit")
include(":app") // Android-приложение: главный экран и навигация
include(":playground") // консольные примеры: запускаются без эмулятора

// Модули лежат в modules/, чтобы не разрастался корень проекта.
// Имя модуля в Gradle — короткое (":experiments"), папка задаётся через projectDir.
includeModule(":core-engine", "modules/core/core-engine") // движок визуализации: Tracer, таймлайн, экран урока
includeModule(":code-extractor", "modules/core/code-extractor") // код опытов для вкладки «Код» — при сборке
includeModule(":lessons", "modules/lessons") // Уроки: лента из карточек теории и опытов
includeModule(":experiments", "modules/experiments") // опыты по темам — главное, что здесь изучать
includeModule(":theory-content", "modules/theory") // теория курса: тексты карточек и список разделов

fun includeModule(path: String, dir: String) {
    include(path)
    project(path).projectDir = file(dir)
}
