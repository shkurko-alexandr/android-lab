# Android Lab

Учебная монорепа: курсы по Android, каждый — приложение с теорией-карточками, уроками и отзывами.

| Папка | Курс | Версии |
|---|---|---|
| [coroutines/](coroutines/README.md) | Coroutines Lab — Kotlin Coroutines и Flow | [CHANGELOG](coroutines/CHANGELOG.md) |
| [compose/](compose/README.md) | Compose Lab — Jetpack Compose | [CHANGELOG](compose/CHANGELOG.md) |

Собранные приложения — [Google Диск, папка courses](https://drive.google.com/drive/folders/1FbV_4omQZ0TXifzGM8AlhOksgIgtRBrW):
в папке курса `<курс>-lab-latest.apk` — последняя версия, `.md` рядом — что в ней нового. Дальше приложение
обновляется само.

Каждый курс — своя Gradle-сборка: в Android Studio открывай папку курса, команды `./gradlew` — оттуда же.
Общий каркас — `lab-kit/` (дизайн-система, теория, отзывы, каркас приложения `shell`) и `build-logic/` (настройка Gradle-модулей):
курсы подключают их через composite build, без публикации. Один каталог версий — `gradle/libs.versions.toml`.

Первый запуск: в `<курс>/local.properties` и `lab-kit/local.properties` — `sdk.dir=…` (Android Studio
создаёт его сам при открытии курса; для `lab-kit` — скопировать строку).
