# Settings-плагин lab.settings и плагин theory-модуля

- Дата: 2026-10-24
- Источник: /tech-review
- Область: build-logic
- Версия: —
- Влияние: 2 — меньше копий настройки сборки (оценка Claude)
- Уверенность: 3 (оценка Claude)
- Сложность: S
- Группа: Техдолг

## Детали
`settings.gradle.kts` курсов совпадают в первых 26 строках (репозитории, каталог, includeBuild, `includeModule`).
Плюс convention-плагин для theory-модуля курса (build-файлы одинаковые).
