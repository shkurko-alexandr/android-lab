# Задачи

Все задачи проекта — здесь, по папкам: `labkit/` (lab-kit, сборка, инструменты, общее), `coroutines/`, `compose/`.
Задача — один файл `<папка>-NNN-slug.md` (`coroutines-007-…`): сделали или передумали — файл удаляется целиком, без
правки соседних (история — в git). Номер — следующий свободный в папке, не переиспользуется. Новая задача — файл и
`python3 tools/issues.py` — пересобирает список ниже (руками не править). Общий топ всех папок таблицей — `python3 tools/issues.py --top 10`; задачи с «Решает владелец» — отдельной таблицей под ним. Одна папка на проект — чтобы целиком перенести во внешнюю систему.

```markdown
# Название — что сделать, коротко

- Дата: 2026-11-04 — когда записали
- Источник: откуда задача — отзыв (Alex, CRL 0.32.1), владелец, `/tech-review`, разбор отзывов
- Область: где править — модуль или раздел (lab-kit/feedback, CRL опыты, CPL теория)
- Версия: к какой версии относится — где заметили (CRL 0.42.2) или «—»
- Влияние: 1–5 — и почему, одной фразой
- Уверенность: 1–5 — надо ли делать
- Сложность: S — до часа, M — полдня, L — день и больше
- Условие: необязательно — «с третьим курсом», «после раздела уроков»
- Решает владелец: необязательно — что выбрать, без чего работа не начнётся («какой из трёх опытов убрать»)

## Детали
Что не так и чем мешает, что уже известно, варианты, как проверить.
```

## Оценка — ICE
Оценка = Влияние × Уверенность × Лёгкость, от 1 до 125. Считает `tools/issues.py`, в задаче не хранится.
- **Влияние**: 5 — теряются данные, ломается учёба или тормозит каждая правка; 3 — заметно лучше учиться или
  быстрее править; 1 — косметика.
- **Уверенность**: 5 — есть факт (отзыв, воспроизведённый баг, повторяется); 3 — вероятно, мнение;
  1 — гипотеза, «решить с владельцем».
- **Лёгкость** — из Сложности: S → 5, M → 3, L → 1.
- **Приоритет** — из оценки: 45 и выше — высокий, 20–44 — средний, ниже 20 — низкий.
- **Условие** — пока не выполнено, задача в списке «Ждут условия», оценка не важна.

RICE не берём: Reach (сколько людей затронет) у учебного приложения одинаков почти для всех задач — владелец
и несколько знакомых, — а у правок каркаса и сборки пользователей нет вовсе.

«(оценка Claude)» в поле — проставлено Claude, владелец не подтверждал.

# Список
По убыванию оценки ICE: оценка (влияние·уверенность·лёгкость) — приоритет.

## lab-kit и общее для курсов — `labkit/`

- [Аналогии: одна на утверждение, оставить лучшие](labkit/labkit-025-one-analogy-per-claim.md) — **60** (4·5·3), высокий
- [Оценки и отзывы: унифицировать после слияния теории и опытов в уроки](labkit/labkit-016-ratings-unify.md) — **45** (3·5·3), высокий
- [Время в текстах — «1s», «1000ms» вместо «1 с», «1000 мс»](labkit/labkit-033-time-units-latin.md) — **45** (3·5·3), высокий
- [Обучалка по приложению](labkit/labkit-002-app-tutorial.md) — **36** (3·4·3), средний
- [Пределы текста и кода — одним набором констант, правила ссылаются на него](labkit/labkit-034-content-limits-constants.md) — **36** (3·4·3), средний
- [Ответ на каверзный вопрос крупнее](labkit/labkit-006-bigger-tricky-answer.md) — **30** (2·3·5), средний
- [Что приложение пишет на устройство](labkit/labkit-009-device-files-cleanup.md) — **30** (2·3·5), средний
- [Settings-плагин lab.settings и плагин theory-модуля](labkit/labkit-011-settings-plugin.md) — **30** (2·3·5), средний
- [Сигнатура нового API на карточке — свёрнутым блоком](labkit/labkit-029-api-signature-on-card.md) — **27** (3·3·3), средний
- [Реестр образов курса: один образ — одно значение, проверкой](labkit/labkit-031-course-images-registry.md) — **27** (3·3·3), средний
- [Подпись шага урока — по содержимому шага](labkit/labkit-032-step-header-by-content.md) — **20** (2·2·5), средний
- [Qodana — инспекции Android Studio из командной строки](labkit/labkit-013-qodana.md) — **12** (2·2·3), низкий
- [Мутационное тестирование (PIT) — проверить тесты на прочность автоматически](labkit/labkit-021-mutation-testing.md) — **12** (2·2·3), низкий
- [Три чтения: режим со скриншотами — вёрстка глазами редактора](labkit/labkit-030-content-review-screens-mode.md) — **12** (2·2·3), низкий
- [Пустая звезда на кнопке отзыва вместо «Оценить»](labkit/labkit-003-feedback-empty-star.md) — **10** (1·2·5), низкий
- [Общий «экран-листалка» для темы теории и темы опытов](labkit/labkit-012-pager-screen.md) — **9** (3·3·1), низкий
- [Разные модели карточек теории](labkit/labkit-001-typed-theory-cards.md) — **6** (2·3·1), низкий
- [Маршруты экранов курса — не в закрытом Route lab-kit](labkit/labkit-014-course-routes-in-lab-kit.md) — **6** (2·3·1), низкий
- [Значок «i» у названия курса: версии и как пользоваться](labkit/labkit-015-course-info-icon.md) — **6** (1·2·3), низкий

Ждут условия:
- [Граф понятий уроков — в lab-kit](labkit/labkit-008-concept-graph-to-lab-kit.md) — когда Compose Lab начнёт уроки
- [Цвет плашки курса — из курса](labkit/labkit-010-course-badge-color.md) — с третьим курсом

## Coroutines Lab — `coroutines/`

- [Где я в курсе: границы модулей в списке уроков](coroutines/coroutines-033-course-map-modules.md) — **60** (4·5·3), высокий
- [Утверждения курса: смысловые дубли и сводный отчёт](coroutines/coroutines-042-claims-duplicates-and-report.md) — **48** (4·4·3), высокий
- [Папки lNN_* в :experiments называются «уроками»](coroutines/coroutines-004-lnn-folders-naming.md) — **45** (3·5·3), высокий
- [Тесты отмены: ждать старта корутины, а не delay(50)](coroutines/coroutines-030-cancellation-test-waits-start.md) — **45** (3·3·5), высокий
- [Документы: ROADMAP и README тем 1 и 6](coroutines/coroutines-015-roadmap-readme-update.md) — **40** (2·4·5), средний
- [Читать удобнее: крупнее описание опыта, озвучка](coroutines/coroutines-027-reading-comfort.md) — **36** (3·4·3), средний
- [Тесты опытов: бюджет времени на каждый опыт вместо общего предела](coroutines/coroutines-029-per-experiment-time-budget.md) — **36** (3·4·3), средний
- [Подсказка под таймлайном: куда смотреть в сложном опыте](coroutines/coroutines-045-timeline-hint.md) — **36** (3·4·3), средний
- [Чужие потоки без корутин — дорожкой (GPS 16.1)](coroutines/coroutines-010-foreign-threads.md) — **30** (2·3·5), средний
- [Проверить на эмуляторе длинные строки лога](coroutines/coroutines-011-emulator-check-long-logs.md) — **30** (2·3·5), средний
- [Кнопка опыта после ухода со страницы](coroutines/coroutines-019-button-after-leaving.md) — **30** (2·3·5), средний
- [error-up: схема распространения ошибки](coroutines/coroutines-007-error-up-scheme.md) — **27** (3·3·3), средний
- [Служебное в коде опытов: 20 оговорок про CoroutineName](coroutines/coroutines-038-service-code-in-experiments.md) — **27** (3·3·3), средний
- [Связать lastLesson с темами опытов](coroutines/coroutines-001-last-lesson-from-topics.md) — **25** (1·5·5), средний
- [playground — на плагине lab.kotlin.library](coroutines/coroutines-003-playground-plugin.md) — **25** (1·5·5), средний
- [Методика: модули 3–8 заново — с самопроверкой автора и повторным чтением](coroutines/coroutines-044-method-modules-3-8-redo.md) — **20** (5·4·1), средний
- [core-engine: убрать уровень modules/core, testutil — в test-fixtures](coroutines/coroutines-002-core-engine-layout.md) — **18** (2·3·3), низкий
- [Lane хранит Job](coroutines/coroutines-021-lane-holds-job.md) — **18** (2·3·3), низкий
- [Альбомная ориентация — без строки пути «Опыты › тема»](coroutines/coroutines-014-landscape-path-line.md) — **15** (1·3·5), низкий
- [default-cpu: очередь диспетчера пунктиром](coroutines/coroutines-006-default-cpu-queue.md) — **12** (2·2·3), низкий
- [Значения Flow на таймлайне](coroutines/coroutines-009-flow-values-on-timeline.md) — **12** (4·3·1), низкий
- [Сравнение запусков с дорожками потоков](coroutines/coroutines-013-compare-thread-lanes.md) — **12** (2·2·3), низкий
- [Tracer — две роли](coroutines/coroutines-016-tracer-two-roles.md) — **12** (2·2·3), низкий
- [ExperimentCode — самописный разбор Kotlin](coroutines/coroutines-017-experiment-code-parser.md) — **6** (1·2·3), низкий
- [detekt CognitiveComplexMethod](coroutines/coroutines-022-detekt-cognitive-complexity.md) — **6** (1·2·3), низкий
- [Полезные ссылки по теме — в диалоге «Подробнее»](coroutines/coroutines-005-theory-links-dialog.md) — **5** (1·1·5), низкий

Ждут условия:
- [Опыты «под вопросом» в уроках — решение владельца](coroutines/coroutines-008-questionable-experiments.md) — после прохода модуля по методике (`coroutines-044` и дальше) — пересмотреть, что осталось
- [Разобрать то, что не вошло в уроки: 17 карточек теории и 27 опытов](coroutines/coroutines-024-unused-after-three-sections.md) — после проходов модулей по методике (`coroutines-044` и дальше)
- [Урок про Deadlock и Starvation — из убранных «Основ»](coroutines/coroutines-025-deadlock-starvation-lesson.md) — после разбора `coroutines-024`
- [Уроки 30, 35, 41 — по 3 опыта, а правило — не больше 2](coroutines/coroutines-028-lessons-with-three-experiments.md) — после прохода модуля по методике (`coroutines-044` и дальше) — пересмотреть, что осталось
- [Отзывы на карточки уроков 0.40.1–0.44.1 — разобрать и поправить](coroutines/coroutines-031-feedback-lesson-cards.md) — после прохода модуля по методике (`coroutines-044` и дальше) — пересмотреть, что осталось
- [Отзывы на опыты 0.32.1–0.43.3 — разобрать и поправить](coroutines/coroutines-032-feedback-experiments.md) — после прохода модуля по методике (`coroutines-044` и дальше) — пересмотреть, что осталось
- [Ревью контента 2026-11-05: 9 пунктов без решения](coroutines/coroutines-039-content-review-decisions.md) — после прохода модулей по методике (`coroutines-044` и дальше)
- [Методика: модули 9–14 (уроки 27–46) по каркасу](coroutines/coroutines-043-method-modules-9-14.md) — после `coroutines-044`

## Compose Lab — `compose/`

- [Тема «Производительность Compose»](compose/compose-001-compose-performance-topic.md) — **9** (3·1·3), низкий

Ждут условия:
- [Уроки Compose Lab — от результата и графа, не нарезкой из карточек](compose/compose-002-lessons-from-outcomes.md) — после пилота методики в CRL (`coroutines-034`)
