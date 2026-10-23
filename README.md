# Android Lab

Учебная монорепа: курсы по Android, каждый — приложение с теорией-карточками, уроками и отзывами.

| Папка | Курс | Версии |
|---|---|---|
| [coroutines/](coroutines/README.md) | Coroutines Lab — Kotlin Coroutines и Flow | [CHANGELOG](coroutines/CHANGELOG.md) |
| [compose/](compose/README.md) | Compose Lab — Jetpack Compose | [CHANGELOG](compose/CHANGELOG.md) |

Каждый курс — своя Gradle-сборка: в Android Studio открывай папку курса, команды `./gradlew` — оттуда же.
Общий каркас — `lab-kit/` (дизайн-система, теория, отзывы, каркас приложения `shell`) и `build-logic/` (настройка Gradle-модулей):
курсы подключают их через composite build, без публикации. Один каталог версий — `gradle/libs.versions.toml`.

Первый запуск: в `<курс>/local.properties` и `lab-kit/local.properties` — `sdk.dir=…` (Android Studio
создаёт его сам при открытии курса; для `lab-kit` — скопировать строку).
