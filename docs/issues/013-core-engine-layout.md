# core-engine: убрать уровень modules/core, testutil — в test-fixtures

- Дата: 2026-10-24
- Источник: /tech-review
- Область: CRL core-engine, experiments
- Версия: —
- Сложность: M
- Уверенность: средняя (оценка Claude)
- Приоритет: низкий (оценка Claude)

## Детали
Убрать лишний уровень `modules/core/` (demo-фикстуры уже переехали к урокам); `testutil` опытов — в test-fixtures,
чтобы его видели другие модули.
