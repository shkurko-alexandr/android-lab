# Coroutines Lab — инструкции для Claude

Общие правила репозитория (язык, сборка, версии, отзывы, git) — в `../CLAUDE.md`. Здесь — только этот курс.

Учебный Android-проект: владелец изучает Kotlin Coroutines и Flow на практике.
Цель кода — понятность для изучающего, а не production-архитектура. План уроков и статус — `docs/ROADMAP.md`.

## Стиль
- Compose здесь — минимальная UI-обвязка: без сложных Compose-тем (Compose изучается в `../compose`).

## Структура
```
app/                     :app — Application (LabApplication), MainActivity (LabActivity + уроки), главный экран
modules/lessons/         :lessons — уроки (главное, что изучается)
modules/theory/          :theory-content — тексты карточек (content/) и список разделов (CoroutinesTheory.kt)
modules/core/core-engine/  :core-engine — корень shkurko.lab.coroutines.core.engine, пакеты по понятиям:
                         model (ExperimentTopic, Experiment, ExperimentStep, Timeline — из чего опыты), trace (Tracer — запись),
                         progress (ExperimentProgress, TopicProgress — что пройдено), run (ExperimentRunner,
                         ExperimentControl — запуск и кнопка), timeline (модель вида таймлайна, без Compose),
                         ui (Composable и состояние экрана ExperimentsScreenState)
modules/core/code-extractor/ :code-extractor — JVM, при сборке: код опытов из *Experiments.kt для вкладки «Код»
                         (ExperimentCode) → assets code/<тема>/<id>.kt; задача :lessons:extractExperimentCode
playground/              консольные примеры к урокам (обычная JVM), свой пакет playground.*
```
- Из `../lab-kit`: `shkurko.lab:shell` (навигация на Navigation 3 — `Route`, экраны теории, отзывы, главный экран — LabShell),
  `:design-system`, `:theory-testing` (правила карточек для теста).
- Корневой пакет и `applicationId` — `shkurko.lab.coroutines`. Исходники в `src/main/kotlin`, `src/test/kotlin`.
- Зависимости: `app → lessons → core-engine → design-system`, `app → theory-content → theory`, `app → shell`
  (shell подключает плагин `lab.android.application`).
  Адрес таблицы отзывов — `feedback.url` в `local.properties` (`../docs/FEEDBACK.md`).

## Движок опытов: логика отдельно от рисования
- Решения — в обычных классах с тестами: что рисует таймлайн — `timeline/TimelineModel` (состояние дорожки → вид —
  только в `LaneView`, геометрия полос и значков — только в `TrackGeometry`), кнопка опыта — `lesson/ExperimentControl`.
  Направление пакетов (ui → timeline и run → progress, code, model, trace; в `timeline` и ниже нет Compose) проверяет `PackageRulesTest`.
- Composable в `ui` только рисуют модель; функция — не сложнее 15 и не длиннее 120 строк (`./gradlew detekt`,
  метрики — `/tech-review arch`).

## Урок = 4 части
Опыты урока в приложении — **тема опытов** (`ExperimentTopic`, раздел «Опыты»), каждый — **опыт** (`Experiment`): страница с вкладками
«Код · Таймлайн · Лог». Код опыта на экране — тело `Experiment { … }` из исходника, вырезанное при сборке (`:code-extractor`), поэтому в теле
опыта — только то, что стоит показать; служебное — в `XxxSupport.kt`.

1. `modules/lessons/.../lessons/lNN_*/`: `Xxx.kt` — что изучаем (логика без трассировки, её проверяют тесты),
   `XxxExperiments.kt` — опыты для экрана, `XxxSupport.kt` — подставки (фейковые API, замеры).
2. `README.md` рядом: цель, как изучать, под капотом, идиомы, частые ошибки, задания, вопросы для самопроверки в `<details>`.
3. Тесты в `modules/lessons/src/test/...` — JUnit 5 + `runTest`; `MainDispatcherExtension` в `testutil`.
4. Консольный пример `playground/.../lNN/` — свой пакет, `fun main(): Unit = runBlocking { … }`.

После урока: добавить его в `experimentTopics` (убрать из `plannedTopics`), отметить в `docs/ROADMAP.md`,
пополнить карточки теории (в т.ч. «Лучшие практики» и «Устранение проблем»).

## Теория
Общие правила карточек — `../docs/CARDS.md`. План и статус — `docs/THEORY_PLAN.md` (согласован, менять только с владельцем).
- Фокус курса: каждая карточка помогает писать, читать или чинить многопоточный код с корутинами и Flow.
- 8 разделов: Основы (ликбез по многопоточности) · Корутины · Flow (в каждом своё «Под капотом») ·
  Лучшие практики · Устранение проблем (ошибки «плохо → так лучше», синхронизация, отладка) · Тестирование ·
  Миграция · Каверзные вопросы (необязательный).
- Разделы — `CoroutinesTheory.kt`, темы — `modules/theory/.../content/<папка раздела>/*Topic.kt`.
- Тесты: `TheoryContentTest` (общие правила из lab-kit), `TheorySearchTest` — на контенте курса.
- Ссылки `experimentTopic(N, focus)` с карточек обещают конкретные опыты: делая тему опытов N, сверить их
  (`grep "experimentTopic(N," modules/theory`).

## Сборка и проверка
Команды — из этой папки (см. `../CLAUDE.md`), плюс:
```bash
./gradlew :playground:run -Pmain=playground.l01.L01_ContinuationKt
```
- Проверка UI на эмуляторе: `../tools/emulator/goto.sh "<раздел>" "<тема>" "<заголовок карточки>" shot.png` —
  открыть карточку и снять скриншот; `tap.sh "<текст>"` — нажать; `wait-idle.sh` — разбудить экран и дождаться,
  пока эмулятор освободится после установки (иначе ANR и пустые скриншоты).
- Массовые правки карточек — `../tools/cards.py` (вставить, перенести, заменить, удалить по `id`).
