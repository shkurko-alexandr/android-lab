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
include(":app") // Android-приложение: главный экран и навигация
include(":playground") // консольные примеры: запускаются без эмулятора

// Модули лежат в modules/, чтобы не разрастался корень проекта.
// Имя модуля в Gradle — короткое (":lessons"), папка задаётся через projectDir.
includeModule(":core-design-system", "modules/core/core-design-system") // тема Material 3 и UI-компоненты
includeModule(":core-engine", "modules/core/core-engine") // движок визуализации: Tracer, таймлайн, экран урока
includeModule(":lessons", "modules/lessons") // уроки — главное, что здесь изучать
includeModule(":theory", "modules/theory") // теория: разделы, темы, карточки
includeModule(":feedback", "modules/feedback") // отзывы по карточкам: очередь, отправка, CSV

fun includeModule(path: String, dir: String) {
    include(path)
    project(path).projectDir = file(dir)
}
