// Общие библиотеки курсов. Курс подключает их через includeBuild("../lab-kit") и пишет зависимость
// как на обычную библиотеку: implementation("shkurko.lab:theory") — Gradle подставит этот исходный код.
pluginManagement {
    includeBuild("../build-logic")
    repositories {
        google()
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
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "lab-kit"
include(":design-system") // тема Material 3, LabScaffold, подсветка Kotlin
include(":theory") // теория: модель, экраны разделов, тем, карточек, поиск, прогресс — без контента
include(":theory-testing") // правила контента теории для тестов курса
include(":feedback") // отзывы: очередь, отправка в Google-таблицу, CSV, шторка
include(":shell") // каркас приложения курса: навигация, экраны теории, отзывы, сервисы
include(":config") // конфиг курса на Google Диске и чтение публичных папок Диска
include(":updater") // автообновление из папки Google Диска: проверка, загрузка, установка
