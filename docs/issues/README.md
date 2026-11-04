# Задачи

Все задачи проекта — здесь, по папкам: `labkit/` (lab-kit, сборка, инструменты, общее), `coroutines/`, `compose/`.
Задача — один файл `<папка>-NNN-slug.md` (`coroutines-007-…`): сделали или передумали — файл удаляется целиком, без
правки соседних (история — в git). Номер — следующий свободный в папке, не переиспользуется. Новая задача — файл и
строка в списке ниже. Одна папка на проект — чтобы целиком перенести во внешнюю систему.

```markdown
# Название — что сделать, коротко

- Дата: 2026-11-04 — когда записали
- Источник: откуда задача — отзыв (Alex, CRL 0.32.1), владелец, `/tech-review`, разбор отзывов
- Область: где править — модуль или раздел (lab-kit/feedback, CRL опыты, CPL теория)
- Версия: к какой версии относится — где заметили (CRL 0.42.2) или «—»
- Сложность: S — до часа, M — полдня, L — день и больше
- Уверенность: надо ли делать — высокая / средняя / низкая (+ «решить с владельцем»)
- Приоритет: высокий / средний / низкий (+ условие: «с третьим курсом»)

## Детали
Что не так и чем мешает, что уже известно, варианты, как проверить.
```

«(оценка Claude)» у уверенности или приоритета — проставлено при переносе бэклога 2026-11-04, владелец не
подтверждал.

# Список
По приоритету, внутри — по номеру.

## lab-kit и общее для курсов — `labkit/`

- [Индикатор очереди отзывов и «Отправить сейчас»](labkit/labkit-004-feedback-queue-indicator.md) — высокий (оценка Claude), M
- [Отправлять очередь отзывов, когда появилась сеть](labkit/labkit-005-feedback-send-on-network.md) — высокий (оценка Claude), S
- [Обучалка по приложению](labkit/labkit-002-app-tutorial.md) — средний (оценка Claude), M
- [Шторка отзыва пропадает при повороте экрана](labkit/labkit-007-feedback-sheet-rotation.md) — средний (оценка Claude), S
- [Общий «экран-листалка» для темы теории и темы опытов](labkit/labkit-012-pager-screen.md) — средний (оценка Claude), L
- [Разные модели карточек теории](labkit/labkit-001-typed-theory-cards.md) — низкий (оценка Claude), L
- [Пустая звезда на кнопке отзыва вместо «Оценить»](labkit/labkit-003-feedback-empty-star.md) — низкий (оценка Claude), S
- [Ответ на каверзный вопрос крупнее](labkit/labkit-006-bigger-tricky-answer.md) — низкий (оценка Claude), S
- [Граф понятий уроков — в lab-kit](labkit/labkit-008-concept-graph-to-lab-kit.md) — низкий (когда CPL начнёт уроки), M
- [Что приложение пишет на устройство](labkit/labkit-009-device-files-cleanup.md) — низкий (оценка Claude), S
- [Цвет плашки курса — из курса](labkit/labkit-010-course-badge-color.md) — низкий (с третьим курсом), S
- [Settings-плагин lab.settings и плагин theory-модуля](labkit/labkit-011-settings-plugin.md) — низкий (оценка Claude), S
- [Qodana — инспекции Android Studio из командной строки](labkit/labkit-013-qodana.md) — низкий (оценка Claude), M
- [Маршруты экранов курса — не в закрытом Route lab-kit](labkit/labkit-014-course-routes-in-lab-kit.md) — низкий, L

## Coroutines Lab — `coroutines/`

- [Уроки 11 и 12 дублируют Main / IO / Default](coroutines/coroutines-023-module4-overlap.md) — высокий (оценка Claude), S
- [Папки lNN_* в :experiments называются «уроками»](coroutines/coroutines-004-lnn-folders-naming.md) — средний (после раздела уроков), M
- [Опыты «под вопросом» — решение владельца](coroutines/coroutines-008-questionable-experiments.md) — средний (оценка Claude), S
- [Значения Flow на таймлайне](coroutines/coroutines-009-flow-values-on-timeline.md) — средний (оценка Claude), L
- [Теория отстаёт от опытов](coroutines/coroutines-012-theory-behind-experiments.md) — средний (оценка Claude), S
- [Нестабильные тесты опытов на настоящих потоках](coroutines/coroutines-018-flaky-real-thread-tests.md) — средний (оценка Claude), M
- [Связать lastLesson с темами опытов](coroutines/coroutines-001-last-lesson-from-topics.md) — низкий (оценка Claude), S
- [core-engine: убрать уровень modules/core, testutil — в test-fixtures](coroutines/coroutines-002-core-engine-layout.md) — низкий (оценка Claude), M
- [playground — на плагине lab.kotlin.library](coroutines/coroutines-003-playground-plugin.md) — низкий (оценка Claude), S
- [Полезные ссылки по теме — в диалоге «Подробнее»](coroutines/coroutines-005-theory-links-dialog.md) — низкий (оценка Claude), S
- [default-cpu: очередь диспетчера пунктиром](coroutines/coroutines-006-default-cpu-queue.md) — низкий (оценка Claude), M
- [error-up: схема распространения ошибки](coroutines/coroutines-007-error-up-scheme.md) — низкий (оценка Claude), M
- [Чужие потоки без корутин — дорожкой (GPS 16.1)](coroutines/coroutines-010-foreign-threads.md) — низкий (оценка Claude), S
- [Проверить на эмуляторе длинные строки лога](coroutines/coroutines-011-emulator-check-long-logs.md) — низкий (оценка Claude), S
- [Сравнение запусков с дорожками потоков](coroutines/coroutines-013-compare-thread-lanes.md) — низкий (оценка Claude), M
- [Альбомная ориентация — без строки пути «Опыты › тема»](coroutines/coroutines-014-landscape-path-line.md) — низкий (оценка Claude), S
- [Документы: ROADMAP и README тем 1 и 6](coroutines/coroutines-015-roadmap-readme-update.md) — низкий (оценка Claude), S
- [Tracer — две роли](coroutines/coroutines-016-tracer-two-roles.md) — низкий, M
- [ExperimentCode — самописный разбор Kotlin](coroutines/coroutines-017-experiment-code-parser.md) — низкий, M
- [Кнопка опыта после ухода со страницы](coroutines/coroutines-019-button-after-leaving.md) — низкий (оценка Claude), S
- [Урок = теория + опыты рядом](coroutines/coroutines-020-lesson-theory-plus-experiments.md) — низкий (оценка Claude), L
- [Lane хранит Job](coroutines/coroutines-021-lane-holds-job.md) — низкий (оценка Claude), M
- [detekt CognitiveComplexMethod](coroutines/coroutines-022-detekt-cognitive-complexity.md) — низкий, M

## Compose Lab — `compose/`

- [Тема «Производительность Compose»](compose/compose-001-compose-performance-topic.md) — низкий (оценка Claude), M
