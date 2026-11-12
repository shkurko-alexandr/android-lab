# core-engine: убрать уровень modules/core, testutil — в test-fixtures

- Дата: 2026-10-24
- Источник: /tech-review
- Область: CRL core-engine, experiments
- Версия: —
- Влияние: 2 — лишний уровень папок и недоступный testutil (оценка Claude)
- Уверенность: 3 (оценка Claude)
- Сложность: M
- Группа: Техдолг

## Детали
Убрать лишний уровень `modules/core/` (demo-фикстуры уже переехали к урокам); `testutil` опытов — в test-fixtures,
чтобы его видели другие модули.
