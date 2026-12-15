# Coroutines Lab — инструкции для Claude

Общие правила репозитория (язык, сборка, версии, отзывы, git) — в `../CLAUDE.md`. Здесь — только этот курс.

Учебный Android-проект: владелец изучает Kotlin Coroutines и Flow на практике.
Цель кода — понятность для изучающего, а не production-архитектура. План уроков — `docs/LESSONS_PLAN.md`.

## Стиль
- Compose здесь — минимальная UI-обвязка: без сложных Compose-тем (Compose изучается в `../compose`).

## Структура
```
app/                     :app — Application (LabApplication), MainActivity (setLabContent: маршруты курса), главный экран
modules/lessons/         :lessons — Уроки и Справочник: model (урок, граф понятий, справочник), content (уроки по модулям),
                         ui (экраны уроков и справочника)
modules/experiments/     :experiments — опыты по темам, папка на тему (главное, что изучается)
modules/theory/          :theory-content — «На практике»: тексты карточек (content/) и список разделов (CoroutinesTheory.kt)
modules/core/core-engine/  :core-engine — корень shkurko.lab.coroutines.core.engine, пакеты по понятиям:
                         model (LessonTopic — урок для экрана; ExperimentTopic, Experiment, ExperimentStep, Timeline), trace (Tracer — запись),
                         progress (ExperimentProgress, TopicProgress — что пройдено), run (ExperimentRunner,
                         ExperimentControl — запуск и кнопка), timeline (модель вида таймлайна, без Compose),
                         ui (Composable и состояние экрана ExperimentsScreenState)
modules/core/code-extractor/ :code-extractor — JVM, при сборке: код опытов из *Experiments.kt для вкладки «Код»
                         (ExperimentCode) → assets code/<тема>/<id>.kt; задача :experiments:extractExperimentCode
playground/              консольные примеры к темам опытов (обычная JVM), свой пакет playground.*
```
- Из `../lab-kit`: `shkurko.lab:shell` (навигация на Navigation 3 — `Route`, экраны теории, отзывы, главный экран — LabShell),
  `:design-system`, `:theory-testing` (правила карточек для теста).
- Корневой пакет и `applicationId` — `shkurko.lab.coroutines`. Исходники в `src/main/kotlin`, `src/test/kotlin`.
- Зависимости: `app → lessons → experiments → core-engine → design-system`, `app → theory-content → theory`, `app → shell`
  (shell подключает плагин `lab.android.application`).
  Адрес таблицы отзывов — `feedback.url` в `local.properties` (`../docs/setup/FEEDBACK.md`).

## Движок опытов
- Логика отдельно от рисования (общее правило — `../CLAUDE.md`): в `timeline` и ниже нет Compose, направление пакетов
  проверяет `PackageRulesTest`; сложность и длину функций — detekt (метрики — `/review-tech arch`).

## Уроки
Главный раздел приложения. Все 45 уроков пройдены по брифу автора; дальше правим
по отзывам и оценкам, а не вычиткой. Задачи — `../docs/backlog/README.md`.
- Перед правкой текста — `../docs/product/content/AUTHOR.md` (бриф автора: принципы и образцы), его достаточно.
- Меняется состав урока — ещё `METHOD.md` (утверждения, шаги, опыты), `CARDS.md` (оформление), `LESSONS.md` (порядок
  понятий, «магия») там же.
- Код — `modules/lessons/.../content/ModuleNLessons.kt`: шаги урока, свои карточки, утверждения (`Lesson.claims`,
  у шага — `serves`); понятия — `Concepts.kt`. Опыты урока лежат в `modules/experiments` (ниже).
- `docs/LEARNER.md` — что ученик знает на входе; `docs/LESSONS_PLAN.md` — план, каркас модулей и решения владельца
  (большой: читать раздел своего модуля); `docs/reviews/` — история проходов модулей 3–7, для работы не нужна.
- `docs/LESSON_CLAIMS.md`, `docs/LESSON_GRAPH.md` и `docs/EXPERIMENT_TOPICS.md` собираются из кода, руками не править:
  `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*CourseDocTest*' --rerun`.
- Проверки: `LessonPlanTest`, `LessonConceptsTest`, `LessonMethodTest`, `LessonClaimsTest`; урок, не приведённый
  к методике, записан долгом в тесте (`MethodDebt`, `ClaimsDebt`) — исправил урок, вычеркни его номер.
- Текст урока, как его видит ученик, и два чтения — skill `review-content`.
- Flow — «flow», не «поток»: «поток» в курсе значит thread.
- Свой код курса (`name`, `log`, `launchMany`…) — только из «Сокращений курса» (`modules/lessons/.../content/Shortcuts.kt`): помощник
  убрали или добавили — поправить строку там; уроки у строки и пропуски ловит `ReferenceTest`. Имя корутины —
  `name("send")`, с номером — `name("upload", i)`, без склейки строки.
- Источники внутри `combine`, `flatMapLatest`, `sample` идут в своих корутинах: их паузы видны на таймлайне, только
  если дать источнику дорожку (`watch()` и `flowOn(name(…))`).
- Наглядность движка (строки «чем кончилась», пульс main, дорожки потоков) — флагом `Timeline` и только в опытах,
  где она — суть вопроса: в остальных лог раздувается повторами.
- `runTest` в коде уроков — только в модуле «Тестирование».

## Тема опытов = 4 части
Папка `experiments/<тема>` (`cancellation`) — **тема опытов** (`ExperimentTopic`, `id` — имя папки). Это не урок, и номера у неё
нет: порядок задают уроки, где какая тема — `docs/EXPERIMENT_TOPICS.md` (собирается из кода). Отдельного раздела
в приложении нет, опыты открываются из уроков и справочника; каждый — **опыт** (`Experiment`): страница с вкладками
«Код · Таймлайн · Лог». Код опыта на экране — тело `Experiment { … }` из исходника, вырезанное при сборке (`:code-extractor`), поэтому в теле
опыта — только то, что стоит показать; служебное — в `XxxSupport.kt`.

1. `modules/experiments/.../experiments/<тема>/`: `Xxx.kt` — что изучаем (логика без трассировки, её проверяют тесты),
   `XxxExperiments.kt` — опыты для экрана, `XxxSupport.kt` — подставки (фейковые API, замеры).
2. `README.md` рядом: цель, как изучать, под капотом, идиомы, частые ошибки, задания, вопросы для самопроверки в `<details>`.
3. Тесты в `modules/experiments/src/test/...` — JUnit 5 + `runTest`; `MainDispatcherExtension` в `testutil`.
4. Консольный пример `playground/.../<тема>/` — свой пакет, `fun main(): Unit = runBlocking { … }`.

Новую тему — добавить в `experimentTopics` (список в тестах `:experiments`, полноту сверяет тест). Шаг урока —
`Experiment(cancellationExperiments, "<id>")`; опыт виден в приложении, только если он стоит в уроке
(`modules/lessons`). Рецепты и ошибки — карточками «На практике» со ссылкой на урок.

## «На практике» (теория курса)
Общие правила карточек — `../docs/product/content/CARDS.md`. План и статус — `docs/THEORY_PLAN.md` (согласован, менять только с владельцем).
Понятие объясняет урок, карточка «На практике» — как применять, чинить, переводить проект; справочник собирается из
уроков сам (`../docs/product/specs/reference.md`).
- Фокус курса: каждая карточка помогает писать, читать или чинить многопоточный код с корутинами и Flow.
- Разделы (список — в `docs/THEORY_PLAN.md`) — `CoroutinesTheory.kt`, темы — `modules/theory/.../content/<папка раздела>/*Topic.kt`.
- Тесты: `TheoryContentTest` (общие правила из lab-kit); поиск по урокам и теории — `CourseSearchTest` (`modules/lessons`).
- Ссылки `lessonLink(N, focus)` с карточек ведут в урок N и обещают в нём конкретный опыт: меняя опыты урока N,
  сверить их (`grep "lessonLink(N," modules/theory/src/main/kotlin/shkurko/lab/coroutines/theory/content`).

## Сборка и проверка
Команды — из этой папки (см. `../CLAUDE.md`), плюс:
```bash
./gradlew :playground:run -Pmain=playground.suspension.ContinuationKt
```
- Проверка UI на эмуляторе: `../tools/emulator/goto.sh "<раздел>" "<тема>" "<заголовок карточки>" shot.png` —
  открыть карточку и снять скриншот; `tap.sh "<текст>"` — нажать; `wait-idle.sh` — разбудить экран и дождаться,
  пока эмулятор освободится после установки (иначе ANR и пустые скриншоты).
- Массовые правки карточек — `../tools/cards.py` (вставить, перенести, заменить, удалить по `id`).
