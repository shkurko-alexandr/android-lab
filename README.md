# Android Lab

> Interactive Android courses, each one an app. **Coroutines Lab** teaches Kotlin Coroutines and Flow: you read a card,
> predict the result, run real code and watch it on a live timeline. The app and the docs are in Russian.

Курсы по Android в виде приложений. Главный — **Coroutines Lab**: 45 уроков о Kotlin Coroutines и Flow. Читаешь карточку,
предсказываешь результат, запускаешь настоящий код — и видишь на таймлайне, какая корутина на каком потоке работала,
ждала, отменилась или упала.

| Главный экран | Опыт: два запроса по очереди — 2 с, вместе — 1 с |
|---|---|
| <img src="docs/images/home.png" width="280" alt="Главный экран Coroutines Lab"> | <img src="docs/images/experiment.png" width="280" alt="Опыт с таймлайном корутин"> |

Скриншоты — из Coroutines Lab 0.50.1; в новых версиях экраны могут немного отличаться.

| Папка | Курс | Состояние | Версии |
|---|---|---|---|
| [coroutines/](coroutines/README.md) | Coroutines Lab — Kotlin Coroutines и Flow | готов, дорабатывается по отзывам | [CHANGELOG](coroutines/CHANGELOG.md) |
| [compose/](compose/README.md) | Compose Lab — Jetpack Compose | черновик: карточки теории, без уроков | [CHANGELOG](compose/CHANGELOG.md) |

## Запуск
Нужны Android Studio и телефон или эмулятор с Android 8.0+ (API 26).

1. В Android Studio открой **папку курса** (`coroutines/`), а не корень: каждый курс — своя Gradle-сборка.
2. Дождись Gradle Sync и запусти конфигурацию `app`.

Из терминала — с `ANDROID_HOME`, указывающим на Android SDK, и JDK из Android Studio в `JAVA_HOME`:
```bash
cd coroutines
./gradlew :app:installDebug     # собрать и поставить
./gradlew testDebugUnitTest     # тесты курса и общих библиотек
```
Отзывы и автообновление в такой сборке выключены: их адреса в репозитории не хранятся.

## Как устроено
```
coroutines/, compose/     курсы: приложение, уроки, теория
lab-kit/                  общий каркас:
  shell                     навигация, главный экран, поиск
  theory, theory-testing    карточки теории и проверки их содержимого
  design-system             тема и общие компоненты
  feedback                  отзывы с карточек, очередь без сети
  updater, config           автообновление
build-logic/              convention-плагины Gradle
gradle/libs.versions.toml один каталог версий на все сборки
docs/                     спеки, соглашения, задачи, разборы ошибок
```
Курсы подключают `lab-kit/` прямо исходниками (Gradle composite build): публиковать библиотеки не нужно, правка
в каркасе сразу видна в обоих курсах.

Kotlin, Jetpack Compose, Material 3, Navigation 3, kotlinx-coroutines, JUnit 5, Turbine. Без DI-библиотеки —
почему так и где ещё отступаем от рекомендаций Android: [KOTLIN.md](docs/code/KOTLIN.md), раздел 13.

## С чего читать код
- [`Tracer.kt`](coroutines/modules/core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/engine/trace/Tracer.kt) —
  записывает, что происходит с корутинами; [`TimelineModel.kt`](coroutines/modules/core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/engine/timeline/TimelineModel.kt)
  превращает запись в таймлайн.
- [`experiments/`](coroutines/modules/experiments/src/main/kotlin/shkurko/lab/coroutines/experiments) — опыты по темам. Часть кода
  **нарочно плохая**: блокировки main, гонки, проглоченная отмена — это и показывает урок.
- [`MainActivity.kt`](coroutines/app/src/main/kotlin/shkurko/lab/coroutines/app/MainActivity.kt) — как курс подключается к каркасу.

## Как ведётся
Проект делается вместе с Claude Code: правила для него — в [CLAUDE.md](CLAUDE.md).
- поведение описано [спеками](docs/product/specs/README.md), правила ссылаются на тесты;
- перед каждым пушем — ktlint, detekt, Android Lint и сборка без предупреждений ([`tools/check.sh`](tools/check.sh));
- баги, найденные людьми, разобраны в [fuckups](docs/history/fuckups/README.md), задачи — в [backlog](docs/backlog/README.md).

## Лицензия
[Apache 2.0](LICENSE). Часть skills в `.claude/skills/` и `.claude/vendor/android-skills/` — копии из [android/skills](https://github.com/android/skills) от Google,
тоже Apache 2.0: лицензия лежит в папке каждого.
